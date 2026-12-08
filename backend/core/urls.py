from django.urls import path
from .views import JobListCreate, CategoryList

urlpatterns = [
    path('jobs/', JobListCreate.as_view()),
    path('categories/', CategoryList.as_view()),
]