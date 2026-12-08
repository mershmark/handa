from django.contrib import admin
from .models import Category, Job, Profile

admin.site.register(Category)
admin.site.register(Job)


@admin.register(Profile)
class ProfileAdmin(admin.ModelAdmin):
    list_display = ['user', 'role', 'category', 'service_area', 'is_verified']
    list_editable = ['is_verified']
    list_filter = ['role', 'is_verified']