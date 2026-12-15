from django.contrib.auth.models import User
from django.db.models import Avg
from rest_framework import serializers
from .models import Job, Category, Profile, Offer, Review, Message, Notification


class CategorySerializer(serializers.ModelSerializer):
    class Meta:
        model = Category
        fields = ['id', 'name']


class JobSerializer(serializers.ModelSerializer):
    client_name = serializers.SerializerMethodField()
    provider_name = serializers.SerializerMethodField()
    offers_count = serializers.SerializerMethodField()
    is_mine = serializers.SerializerMethodField()
    is_assigned_to_me = serializers.SerializerMethodField()
    my_offer_status = serializers.SerializerMethodField()
    reviewed = serializers.SerializerMethodField()
    review_rating = serializers.SerializerMethodField()
    review_comment = serializers.SerializerMethodField()

    class Meta:
        model = Job
        fields = ['id', 'title', 'description', 'category', 'status', 'created_at',
                  'client', 'client_name', 'provider', 'provider_name', 'agreed_price',
                  'budget_min', 'budget_max', 'location',
                  'offers_count', 'is_mine', 'is_assigned_to_me', 'my_offer_status',
                  'reviewed', 'review_rating', 'review_comment']
        read_only_fields = ['client', 'status', 'created_at', 'provider', 'agreed_price']

    def _user(self):
        request = self.context.get('request')
        return request.user if request else None

    def get_client_name(self, obj):
        if obj.client is None:
            return ''
        return obj.client.first_name or obj.client.username

    def get_provider_name(self, obj):
        if obj.provider is None:
            return ''
        return obj.provider.first_name or obj.provider.username

    def get_offers_count(self, obj):
        return obj.offers.count()

    def get_is_mine(self, obj):
        u = self._user()
        return bool(u and obj.client_id == u.id)

    def get_is_assigned_to_me(self, obj):
        u = self._user()
        return bool(u and obj.provider_id == u.id)

    def get_my_offer_status(self, obj):
        u = self._user()
        if not u or not u.is_authenticated:
            return None
        o = obj.offers.filter(provider=u).first()
        return o.status if o else None

    def get_reviewed(self, obj):
        return Review.objects.filter(job=obj).exists()

    def get_review_rating(self, obj):
        r = Review.objects.filter(job=obj).first()
        return r.rating if r else None

    def get_review_comment(self, obj):
        r = Review.objects.filter(job=obj).first()
        return r.comment if r else None


class RegisterSerializer(serializers.Serializer):
    username = serializers.CharField(max_length=150)
    password = serializers.CharField(min_length=6, write_only=True)
    full_name = serializers.CharField(max_length=150, required=False, allow_blank=True)
    phone = serializers.CharField(max_length=20, required=False, allow_blank=True)
    role = serializers.ChoiceField(choices=['client', 'provider'])

    def validate_username(self, value):
        if User.objects.filter(username__iexact=value).exists():
            raise serializers.ValidationError('This username is already used.')
        return value

    def create(self, data):
        user = User.objects.create_user(
            username=data['username'],
            password=data['password'],
            first_name=data.get('full_name', ''),
        )
        Profile.objects.create(user=user, role=data['role'], phone=data.get('phone', ''))
        return user


class ProfileSerializer(serializers.ModelSerializer):
    name = serializers.SerializerMethodField()
    category_name = serializers.SerializerMethodField()
    avg_rating = serializers.SerializerMethodField()
    reviews_count = serializers.SerializerMethodField()
    photo_url = serializers.SerializerMethodField()

    class Meta:
        model = Profile
        fields = ['id', 'user', 'name', 'role', 'phone', 'bio', 'skills', 'service_area',
                  'category', 'category_name', 'experience_years', 'is_verified',
                  'avg_rating', 'reviews_count', 'photo_url']
        read_only_fields = ['id', 'user', 'role', 'is_verified']

    def get_name(self, obj):
        return obj.user.first_name or obj.user.username

    def get_category_name(self, obj):
        return obj.category.name if obj.category else ''

    def get_avg_rating(self, obj):
        avg = Review.objects.filter(provider=obj.user).aggregate(a=Avg('rating'))['a']
        return round(avg, 1) if avg else 0.0

    def get_reviews_count(self, obj):
        return Review.objects.filter(provider=obj.user).count()

    def get_photo_url(self, obj):
        return obj.photo.url if obj.photo else None


class OfferSerializer(serializers.ModelSerializer):
    provider_name = serializers.SerializerMethodField()
    provider_verified = serializers.SerializerMethodField()

    class Meta:
        model = Offer
        fields = ['id', 'job', 'provider', 'provider_name', 'provider_verified',
                  'price', 'message', 'status', 'created_at']
        read_only_fields = fields

    def get_provider_name(self, obj):
        return obj.provider.first_name or obj.provider.username

    def get_provider_verified(self, obj):
        p = getattr(obj.provider, 'profile', None)
        return bool(p and p.is_verified)


class OfferInputSerializer(serializers.Serializer):
    price = serializers.IntegerField(min_value=1)
    message = serializers.CharField(required=False, allow_blank=True)


class ReviewSerializer(serializers.ModelSerializer):
    client_name = serializers.SerializerMethodField()
    job_title = serializers.SerializerMethodField()

    class Meta:
        model = Review
        fields = ['id', 'job', 'job_title', 'client_name', 'rating', 'comment', 'created_at']
        read_only_fields = fields

    def get_client_name(self, obj):
        return obj.client.first_name or obj.client.username

    def get_job_title(self, obj):
        return obj.job.title


class ReviewInputSerializer(serializers.Serializer):
    rating = serializers.IntegerField(min_value=1, max_value=5)
    comment = serializers.CharField(required=False, allow_blank=True)


class MessageSerializer(serializers.ModelSerializer):
    sender_name = serializers.SerializerMethodField()
    mine = serializers.SerializerMethodField()

    class Meta:
        model = Message
        fields = ['id', 'job', 'sender', 'sender_name', 'text', 'created_at', 'mine']
        read_only_fields = fields

    def get_sender_name(self, obj):
        return obj.sender.first_name or obj.sender.username

    def get_mine(self, obj):
        request = self.context.get('request')
        return bool(request and obj.sender_id == request.user.id)


class NotificationSerializer(serializers.ModelSerializer):
    class Meta:
        model = Notification
        fields = ['id', 'text', 'job', 'is_read', 'created_at']
        read_only_fields = fields