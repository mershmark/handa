from django.urls import path
from .views import (JobListCreate, CategoryList, register, login, me,
                    my_profile, ProviderList)

urlpatterns = [
    path('jobs/', JobListCreate.as_view()),
    path('categories/', CategoryList.as_view()),
    path('register/', register),
    path('login/', login),
    path('me/', me),
    path('profile/', my_profile),
    path('providers/', ProviderList.as_view()),
]