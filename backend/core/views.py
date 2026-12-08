from django.contrib.auth import authenticate
from rest_framework import generics, status
from rest_framework.authtoken.models import Token
from rest_framework.decorators import api_view, permission_classes
from rest_framework.permissions import AllowAny
from rest_framework.response import Response

from .models import Job, Category, Profile
from .serializers import JobSerializer, CategorySerializer, RegisterSerializer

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

class JobListCreate(generics.ListCreateAPIView):
    queryset = Job.objects.all().order_by('-created_at')
    serializer_class = JobSerializer

    def perform_create(self, serializer):
        serializer.save(client=self.request.user)

class CategoryList(generics.ListAPIView):
    queryset = Category.objects.all()
    serializer_class = CategorySerializer
    permission_classes = [AllowAny]