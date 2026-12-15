from rest_framework.decorators import api_view, parser_classes
from rest_framework.parsers import MultiPartParser
from rest_framework.response import Response

from .models import Profile
from .serializers import ProfileSerializer


@api_view(['POST'])
@parser_classes([MultiPartParser])
def upload_photo(request):
    f = request.FILES.get('photo')
    if f is None:
        return Response({'detail': 'No photo sent.'}, status=400)
    if f.size > 3 * 1024 * 1024:
        return Response({'detail': 'Photo is too big (max 3 MB).'}, status=400)
    profile, _ = Profile.objects.get_or_create(user=request.user)
    profile.photo.save(f.name, f, save=True)
    return Response(ProfileSerializer(profile).data)