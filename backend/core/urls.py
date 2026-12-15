from django.urls import path
from .views import (JobListCreate, JobDetail, CategoryList, register, login, me,
                    my_profile, ProviderList, job_offers, accept_offer,
                    set_status, my_orders, job_review, provider_reviews,
                    job_messages, my_chats, job_matches,
                    notifications, unread_count, mark_read)
from .photo_views import upload_photo

urlpatterns = [
    path('jobs/', JobListCreate.as_view()),
    path('jobs/<int:pk>/', JobDetail.as_view()),
    path('jobs/<int:pk>/offers/', job_offers),
    path('jobs/<int:pk>/status/', set_status),
    path('jobs/<int:pk>/review/', job_review),
    path('jobs/<int:pk>/messages/', job_messages),
    path('jobs/<int:pk>/matches/', job_matches),
    path('offers/<int:pk>/accept/', accept_offer),
    path('orders/', my_orders),
    path('chats/', my_chats),
    path('categories/', CategoryList.as_view()),
    path('register/', register),
    path('login/', login),
    path('me/', me),
    path('profile/', my_profile),
    path('providers/', ProviderList.as_view()),
    path('providers/<int:user_id>/reviews/', provider_reviews),
    path('notifications/', notifications),
    path('notifications/unread/', unread_count),
    path('notifications/read/', mark_read),
        path('profile/photo/', upload_photo),
]