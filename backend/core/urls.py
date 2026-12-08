from django.urls import path
from .views import JobListCreate, CategoryList, register, login, me

urlpatterns = [
    path('jobs/', JobListCreate.as_view()),
    path('categories/', CategoryList.as_view()),
    path('register/', register),
    path('login/', login),
    path('me/', me),
]