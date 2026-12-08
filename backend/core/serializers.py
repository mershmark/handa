from django.contrib.auth.models import User
from rest_framework import serializers
from .models import Job, Category, Profile


class CategorySerializer(serializers.ModelSerializer):
    class Meta:
        model = Category
        fields = ['id', 'name']


class JobSerializer(serializers.ModelSerializer):
    client_name = serializers.SerializerMethodField()

    class Meta:
        model = Job
        fields = ['id', 'title', 'description', 'category', 'status',
                  'created_at', 'client', 'client_name']
        read_only_fields = ['client', 'status', 'created_at']

    def get_client_name(self, obj):
        if obj.client is None:
            return ''
        return obj.client.first_name or obj.client.username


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

    class Meta:
        model = Profile
        fields = ['id', 'name', 'role', 'phone', 'bio', 'skills', 'service_area',
                  'category', 'category_name', 'experience_years', 'is_verified']
        read_only_fields = ['id', 'role', 'is_verified']

    def get_name(self, obj):
        return obj.user.first_name or obj.user.username

    def get_category_name(self, obj):
        return obj.category.name if obj.category else ''