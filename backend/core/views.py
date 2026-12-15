from django.contrib.auth import authenticate
from django.db import transaction
from django.db.models import Avg, F, Q
from django.shortcuts import get_object_or_404
from rest_framework import generics, status
from rest_framework.authtoken.models import Token
from rest_framework.decorators import api_view, permission_classes
from rest_framework.permissions import AllowAny
from rest_framework.response import Response

from .models import Job, Category, Profile, Offer, Review, Message, Notification
from .serializers import (JobSerializer, CategorySerializer, RegisterSerializer,
                          ProfileSerializer, OfferSerializer, OfferInputSerializer,
                          ReviewSerializer, ReviewInputSerializer, MessageSerializer,
                          NotificationSerializer)


def role_of(user):
    p = Profile.objects.filter(user=user).first()
    return p.role if p else 'client'


def display(user):
    return user.first_name or user.username


def notify(user, text, job=None):
    if user is not None:
        Notification.objects.create(user=user, text=text[:300], job=job)


def user_data(user, token=None):
    profile, _ = Profile.objects.get_or_create(user=user)
    data = {
        'id': user.id,
        'username': user.username,
        'full_name': user.first_name,
        'role': profile.role,
        'phone': profile.phone,
    }
    if token:
        data['token'] = token.key
    return data


@api_view(['POST'])
@permission_classes([AllowAny])
def register(request):
    serializer = RegisterSerializer(data=request.data)
    serializer.is_valid(raise_exception=True)
    user = serializer.save()
    token, _ = Token.objects.get_or_create(user=user)
    return Response(user_data(user, token), status=status.HTTP_201_CREATED)


@api_view(['POST'])
@permission_classes([AllowAny])
def login(request):
    user = authenticate(
        username=request.data.get('username', ''),
        password=request.data.get('password', ''),
    )
    if user is None:
        return Response({'detail': 'Wrong username or password.'},
                        status=status.HTTP_400_BAD_REQUEST)
    token, _ = Token.objects.get_or_create(user=user)
    return Response(user_data(user, token))


@api_view(['GET'])
def me(request):
    return Response(user_data(request.user))


@api_view(['GET', 'PATCH'])
def my_profile(request):
    profile, _ = Profile.objects.get_or_create(user=request.user)
    if request.method == 'PATCH':
        s = ProfileSerializer(profile, data=request.data, partial=True)
        s.is_valid(raise_exception=True)
        s.save()
        return Response(s.data)
    return Response(ProfileSerializer(profile).data)


class JobListCreate(generics.ListCreateAPIView):
    # Home shows only open jobs
    queryset = Job.objects.filter(status='open').order_by('-created_at')
    serializer_class = JobSerializer

    def perform_create(self, serializer):
        serializer.save(client=self.request.user)


class JobDetail(generics.RetrieveAPIView):
    queryset = Job.objects.all()
    serializer_class = JobSerializer


class CategoryList(generics.ListAPIView):
    queryset = Category.objects.all()
    serializer_class = CategorySerializer
    permission_classes = [AllowAny]


class ProviderList(generics.ListAPIView):
    serializer_class = ProfileSerializer

    def get_queryset(self):
        qs = Profile.objects.filter(role='provider').select_related('user', 'category')
        cat = self.request.query_params.get('category')
        if cat:
            qs = qs.filter(category_id=cat)
        qs = qs.annotate(avg=Avg('user__reviews_received__rating'))
        return qs.order_by('-is_verified', F('avg').desc(nulls_last=True), '-id')


@api_view(['GET', 'POST'])
def job_offers(request, pk):
    job = get_object_or_404(Job, pk=pk)

    if request.method == 'POST':
        if role_of(request.user) != 'provider':
            return Response({'detail': 'Only providers can send offers.'}, status=403)
        if job.status != 'open':
            return Response({'detail': 'This job is not open.'}, status=400)
        if job.offers.filter(provider=request.user).exists():
            return Response({'detail': 'You already sent an offer for this job.'}, status=400)
        s = OfferInputSerializer(data=request.data)
        s.is_valid(raise_exception=True)
        offer = Offer.objects.create(
            job=job,
            provider=request.user,
            price=s.validated_data['price'],
            message=s.validated_data.get('message', ''),
        )
        notify(job.client,
               f'New offer of {offer.price} ETB from {display(request.user)} on "{job.title}"', job)
        return Response(OfferSerializer(offer).data, status=201)

    # GET: the client sees all offers, a provider sees only his own
    if job.client_id == request.user.id:
        offers = job.offers.all()
    else:
        offers = job.offers.filter(provider=request.user)
    offers = offers.select_related('provider').order_by('price')
    return Response(OfferSerializer(offers, many=True).data)


@api_view(['POST'])
def accept_offer(request, pk):
    offer = get_object_or_404(Offer, pk=pk)
    job = offer.job
    if job.client_id != request.user.id:
        return Response({'detail': 'Only the job owner can accept an offer.'}, status=403)
    if job.status != 'open':
        return Response({'detail': 'This job is not open.'}, status=400)
    others = list(job.offers.exclude(pk=offer.pk).select_related('provider'))
    with transaction.atomic():
        offer.status = 'accepted'
        offer.save()
        job.offers.exclude(pk=offer.pk).update(status='rejected')
        job.provider = offer.provider
        job.agreed_price = offer.price
        job.status = 'accepted'
        job.save()
    notify(offer.provider, f'Your offer was accepted for "{job.title}"', job)
    for o in others:
        notify(o.provider, f'Another provider was chosen for "{job.title}"', job)
    return Response(JobSerializer(job, context={'request': request}).data)


@api_view(['POST'])
def set_status(request, pk):
    job = get_object_or_404(Job, pk=pk)
    new = request.data.get('status')
    uid = request.user.id
    is_client = job.client_id == uid
    is_provider = job.provider_id == uid

    if new == 'in_progress':
        if not is_provider or job.status != 'accepted':
            return Response({'detail': 'Only the chosen provider can start an accepted job.'}, status=403)
    elif new == 'completed':
        if not (is_client or is_provider) or job.status != 'in_progress':
            return Response({'detail': 'Only a job in progress can be completed.'}, status=403)
    elif new == 'cancelled':
        if not is_client or job.status not in ('open', 'accepted'):
            return Response({'detail': 'Only the client can cancel an open or accepted job.'}, status=403)
    else:
        return Response({'detail': 'Wrong status.'}, status=400)

    job.status = new
    job.save()

    other = job.provider if is_client else job.client
    if new == 'in_progress':
        notify(job.client, f'{display(request.user)} started the work on "{job.title}"', job)
    elif new == 'completed':
        notify(other, f'"{job.title}" was marked as completed', job)
    elif new == 'cancelled':
        notify(job.provider, f'"{job.title}" was cancelled by the client', job)
    return Response(JobSerializer(job, context={'request': request}).data)


@api_view(['GET'])
def my_orders(request):
    user = request.user
    if role_of(user) == 'provider':
        jobs = Job.objects.filter(
            Q(provider=user) | Q(offers__provider=user, status='open')
        ).distinct()
    else:
        jobs = Job.objects.filter(client=user)
    jobs = jobs.order_by('-created_at')
    return Response(JobSerializer(jobs, many=True, context={'request': request}).data)


@api_view(['POST'])
def job_review(request, pk):
    job = get_object_or_404(Job, pk=pk)
    if job.client_id != request.user.id:
        return Response({'detail': 'Only the client can review this job.'}, status=403)
    if job.status != 'completed' or job.provider is None:
        return Response({'detail': 'You can review only a completed job.'}, status=400)
    if Review.objects.filter(job=job).exists():
        return Response({'detail': 'You already reviewed this job.'}, status=400)
    s = ReviewInputSerializer(data=request.data)
    s.is_valid(raise_exception=True)
    review = Review.objects.create(
        job=job,
        client=request.user,
        provider=job.provider,
        rating=s.validated_data['rating'],
        comment=s.validated_data.get('comment', ''),
    )
    notify(job.provider, f'{display(request.user)} rated you {review.rating} stars for "{job.title}"', job)
    return Response(ReviewSerializer(review).data, status=201)


@api_view(['GET'])
def provider_reviews(request, user_id):
    reviews = Review.objects.filter(provider_id=user_id).select_related('client', 'job').order_by('-created_at')
    return Response(ReviewSerializer(reviews, many=True).data)


def can_chat(user, job):
    return job.provider_id is not None and user.id in (job.client_id, job.provider_id)


@api_view(['GET', 'POST'])
def job_messages(request, pk):
    job = get_object_or_404(Job, pk=pk)
    if not can_chat(request.user, job):
        return Response({'detail': 'Chat is open only for the client and the chosen provider.'}, status=403)

    if request.method == 'POST':
        text = str(request.data.get('text', '')).strip()
        if not text:
            return Response({'detail': 'Message is empty.'}, status=400)
        m = Message.objects.create(job=job, sender=request.user, text=text)
        other = job.provider if job.client_id == request.user.id else job.client
        notify(other, f'New message from {display(request.user)}: {text[:60]}', job)
        return Response(MessageSerializer(m, context={'request': request}).data, status=201)

    msgs = job.messages.select_related('sender')
    return Response(MessageSerializer(msgs, many=True, context={'request': request}).data)


@api_view(['GET'])
def my_chats(request):
    user = request.user
    jobs = Job.objects.filter(
        Q(client=user) | Q(provider=user), provider__isnull=False
    ).select_related('client', 'provider')
    result = []
    for j in jobs:
        last = j.messages.order_by('-created_at').first()
        other = j.provider if j.client_id == user.id else j.client
        result.append({
            'job_id': j.id,
            'job_title': j.title,
            'other_name': (other.first_name or other.username) if other else '',
            'last_text': last.text if last else '',
            'last_time': last.created_at.isoformat() if last else j.created_at.isoformat(),
        })
    result.sort(key=lambda r: r['last_time'], reverse=True)
    return Response(result)


@api_view(['GET'])
def job_matches(request, pk):
    job = get_object_or_404(Job, pk=pk)
    if job.client_id != request.user.id:
        return Response({'detail': 'Only the job owner can see matches.'}, status=403)
    try:
        from .ai import rank_providers
        profiles = list(
            Profile.objects.filter(role='provider')
            .select_related('user', 'category')
            .annotate(avg=Avg('user__reviews_received__rating'))
        )
        ranked = rank_providers(f"{job.title}. {job.description}", profiles, job.category_id)
    except Exception as e:
        return Response({'detail': f'AI service error: {e}'}, status=503)

    data = []
    for p, score, sim in ranked:
        d = ProfileSerializer(p).data
        d['score'] = round(score, 3)
        d['similarity'] = round(sim, 3)
        data.append(d)
    return Response(data)


@api_view(['GET'])
def notifications(request):
    qs = Notification.objects.filter(user=request.user).order_by('-created_at')[:50]
    return Response(NotificationSerializer(qs, many=True).data)


@api_view(['GET'])
def unread_count(request):
    n = Notification.objects.filter(user=request.user, is_read=False).count()
    return Response({'count': n})


@api_view(['POST'])
def mark_read(request):
    Notification.objects.filter(user=request.user, is_read=False).update(is_read=True)
    return Response({'ok': True})