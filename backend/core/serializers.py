from django.contrib.auth.models import User
from rest_framework import serializers
from .models import Job, Category, Profile, Offer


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

    class Meta:
        model = Job
        fields = ['id', 'title', 'description', 'category', 'status', 'created_at',
                  'client', 'client_name', 'provider', 'provider_name', 'agreed_price',
                  'offers_count', 'is_mine', 'is_assigned_to_me', 'my_offer_status']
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