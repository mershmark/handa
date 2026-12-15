from django.contrib import admin
from .models import Category, Job, Profile, Offer, Review, Message, Notification

admin.site.register(Category)
admin.site.register(Offer)
admin.site.register(Message)
admin.site.register(Notification)


@admin.register(Job)
class JobAdmin(admin.ModelAdmin):
    list_display = ['title', 'client', 'provider', 'status', 'agreed_price', 'location']
    list_filter = ['status']


@admin.register(Profile)
class ProfileAdmin(admin.ModelAdmin):
    list_display = ['user', 'role', 'category', 'service_area', 'is_verified']
    list_editable = ['is_verified']
    list_filter = ['role', 'is_verified']


@admin.register(Review)
class ReviewAdmin(admin.ModelAdmin):
    list_display = ['job', 'client', 'provider', 'rating', 'created_at']