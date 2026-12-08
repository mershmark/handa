from rest_framework import generics
from .models import Job, Category
from .serializers import JobSerializer, CategorySerializer

class JobListCreate(generics.ListCreateAPIView):
    queryset = Job.objects.all().order_by('-created_at')
    serializer_class = JobSerializer

class CategoryList(generics.ListAPIView):
    queryset = Category.objects.all()
    serializer_class = CategorySerializer