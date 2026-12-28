package app.fedilab.android.mastodon.ui.fragment.media;
/* Copyright 2022 Thomas Schneider
 *
 * This file is a part of Fedilab
 *
 * This program is free software; you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation; either version 3 of the
 * License, or (at your option) any later version.
 *
 * Fedilab is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even
 * the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General
 * Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with Fedilab; if not,
 * see <http://www.gnu.org/licenses>. */



import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.OptIn;
import androidx.core.app.ActivityCompat;
import androidx.core.view.ViewCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.PlaybackParameters;
import androidx.media3.common.Player;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.datasource.DataSource;
import androidx.media3.datasource.DefaultDataSource;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.hls.HlsMediaSource;
import androidx.media3.exoplayer.source.MediaSource;
import androidx.media3.exoplayer.source.ProgressiveMediaSource;
import androidx.preference.PreferenceManager;

import com.google.android.material.slider.Slider;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.RequestOptions;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
import com.r0adkll.slidr.Slidr;
import com.r0adkll.slidr.model.SlidrConfig;
import com.r0adkll.slidr.model.SlidrInterface;
import com.r0adkll.slidr.model.SlidrListener;
import com.r0adkll.slidr.model.SlidrPosition;

import app.fedilab.android.R;
import app.fedilab.android.databinding.FragmentSlideMediaBinding;
import app.fedilab.android.mastodon.activities.MediaActivity;
import app.fedilab.android.mastodon.client.entities.api.Attachment;
import app.fedilab.android.mastodon.helper.CacheDataSourceFactory;
import app.fedilab.android.mastodon.helper.Helper;
import app.fedilab.android.mastodon.helper.MediaHelper;
import app.fedilab.android.mastodon.helper.TranslateHelper;
import app.fedilab.android.mastodon.viewmodel.mastodon.TimelinesVM;
import es.dmoral.toasty.Toasty;
import jp.wasabeef.glide.transformations.BlurTransformation;


public class FragmentMedia extends Fragment {


    private ExoPlayer player;
    private String url;
    private boolean canSwipe;
    private Attachment attachment;
    private boolean swipeEnabled;
    private FragmentSlideMediaBinding binding;
    private SlidrInterface slidrInterface;
    private int mediaPictureTranslateAccessibilityActionId = 0;
    private int mediaVideoTranslateAccessibilityActionId = 0;

    private boolean visible = false;
    private float currentVolume = 1.0f;
    private float currentSpeed = 1.0f;

    public FragmentMedia() {
    }


    @OptIn(markerClass = UnstableApi.class)
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {

        binding = FragmentSlideMediaBinding.inflate(inflater, container, false);
        Bundle bundle = this.getArguments();
        if (bundle != null) {
            attachment = (Attachment) bundle.getSerializable(Helper.ARG_MEDIA_ATTACHMENT);
        }
        binding.controls.hide();
        return binding.getRoot();
    }


    @OptIn(markerClass = UnstableApi.class)
    public void toggleController(boolean display) {
        if (display) {
            binding.controls.show();
        } else {
            binding.controls.hide();
        }
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        swipeEnabled = true;

        url = attachment.url;
        binding.mediaPicture.setOnMatrixChangeListener(rect -> {
            if (binding == null) {
                return;
            }
            canSwipe = (binding.mediaPicture.getScale() == 1);
            if (!canSwipe && isAdded() && !requireActivity().isFinishing()) {
                if (!((MediaActivity) requireActivity()).getFullScreen()) {
                    ((MediaActivity) requireActivity()).setFullscreen(true);
                }
                enableSliding(false);
            } else {
                enableSliding(true);
            }
        });

        binding.mediaVideo.setOnClickListener(v -> {
            if (isAdded()) {
                ((MediaActivity) requireActivity()).toogleFullScreen();
            }
        });

        if (attachment.description != null) {
            binding.mediaPicture.setContentDescription(attachment.description);
            mediaPictureTranslateAccessibilityActionId = ViewCompat.addAccessibilityAction(binding.mediaPicture, getString(R.string.translate), (view2, arguments) -> {
                translate();
                return true;
            });

            binding.mediaVideo.setContentDescription(attachment.description);
            mediaVideoTranslateAccessibilityActionId = ViewCompat.addAccessibilityAction(binding.mediaVideo, getString(R.string.translate), (view2, arguments) -> {
                translate();
                return true;
            });
        }

        mediaPictureTranslateAccessibilityActionId = ViewCompat.addAccessibilityAction(binding.mediaPicture, getString(R.string.download), (view2, arguments) -> {
            ((MediaActivity) requireActivity()).saveMedia();
            return true;
        });
        mediaPictureTranslateAccessibilityActionId = ViewCompat.addAccessibilityAction(binding.mediaVideo, getString(R.string.download), (view2, arguments) -> {
            ((MediaActivity) requireActivity()).saveMedia();
            return true;
        });
        mediaPictureTranslateAccessibilityActionId = ViewCompat.addAccessibilityAction(binding.mediaPicture, getString(R.string.share), (view2, arguments) -> {
            ((MediaActivity) requireActivity()).shareMedia();
            return true;
        });
        mediaPictureTranslateAccessibilityActionId = ViewCompat.addAccessibilityAction(binding.mediaVideo, getString(R.string.share), (view2, arguments) -> {
            ((MediaActivity) requireActivity()).shareMedia();
            return true;
        });

        String type = attachment.type;
        String preview_url = attachment.preview_url;
        if (type.equalsIgnoreCase("unknown")) {
            preview_url = attachment.remote_url;
            if (preview_url.toLowerCase().endsWith(".png") || preview_url.toLowerCase().endsWith(".jpg") || preview_url.toLowerCase().endsWith(".jpeg") || preview_url.toLowerCase().endsWith(".gif")) {
                type = "image";
            } else if (preview_url.toLowerCase().endsWith(".mp4") || preview_url.toLowerCase().endsWith(".mp3")) {
                type = "video";
            }
            url = attachment.remote_url;
            attachment.type = type;
        }
        binding.mediaPicture.setZoomable(false);
        binding.mediaPicture.setTransitionName(attachment.url);
        binding.mediaPicture.setVisibility(View.VISIBLE);
        SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(requireActivity());
        boolean expand_media = sharedpreferences.getBoolean(getString(R.string.SET_EXPAND_MEDIA), false);
        if (attachment.status != null && attachment.status.sensitive && !expand_media) {
            loadBlurredMedia(preview_url, type);
        } else {
            loadMedia(preview_url, type);
        }
    }

    /**
     * Display a blurred preview
     */
    private void loadBlurredMedia(String preview_url, String type) {
        binding.loader.setVisibility(View.GONE);
        scheduleStartPostponedTransition(binding.mediaPicture);
        binding.mediaPicture.setZoomable(true);
        binding.mediaPicture.setOnClickListener(v -> {
            if (isAdded()) {
                Glide.with(requireActivity()).clear(binding.mediaPicture);
                loadMedia(preview_url, type);
            }
        });
        if (Helper.isValidContextForGlide(requireActivity())) {
            Glide.with(requireActivity())
                    .load(preview_url)
                    .apply(new RequestOptions().transform(new BlurTransformation(50, 8)))
                    .into(binding.mediaPicture);
        }
    }

    private void loadMedia(String preview_url, String type) {
        binding.mediaPicture.setOnClickListener(v -> {
            if (isAdded()) {
                ((MediaActivity) requireActivity()).toogleFullScreen();
            }
        });
        binding.pbarInf.setScaleY(1f);
        binding.pbarInf.setIndeterminate(true);
        binding.loader.setVisibility(View.VISIBLE);
        scheduleStartPostponedTransition(binding.mediaPicture);
        if (Helper.isValidContextForGlide(requireActivity()) && isAdded()) {
            String finalType1 = type;
            Glide.with(requireActivity())
                    .asDrawable()
                    .dontTransform()
                    .load(preview_url).into(
                            new CustomTarget<Drawable>() {
                                @Override
                                public void onResourceReady(@NonNull final Drawable resource, Transition<? super Drawable> transition) {
                                    if (binding == null || !isAdded() || getActivity() == null) {
                                        return;
                                    }
                                    binding.mediaPicture.setZoomable(true);

                                    Drawable scaledRessource = MediaHelper.rescaleImageIfNeeded(requireActivity(), resource);
                                    binding.mediaPicture.setImageDrawable(scaledRessource);

                                    boolean isAnimatedFormat = MediaHelper.isAnimatedUrl(url);
                                    if (attachment.type.equalsIgnoreCase("image") && !isAnimatedFormat) {
                                        binding.mediaPicture.setVisibility(View.VISIBLE);
                                        final Handler handler = new Handler();
                                        handler.postDelayed(() -> {
                                            if (isAdded() && Helper.isValidContextForGlide(requireActivity())) {
                                                Glide.with(requireActivity())
                                                        .asDrawable()
                                                        .dontTransform()
                                                        .load(url).into(
                                                                new CustomTarget<Drawable>() {
                                                                    @Override
                                                                    public void onResourceReady(@NonNull final Drawable resource, Transition<? super Drawable> transition) {
                                                                        if (binding == null || !isAdded() || getActivity() == null) {
                                                                            return;
                                                                        }
                                                                        binding.loader.setVisibility(View.GONE);
                                                                        Drawable scaledRessource = MediaHelper.rescaleImageIfNeeded(requireActivity(), resource);
                                                                        binding.mediaPicture.setImageDrawable(scaledRessource);
                                                                        binding.mediaPicture.setZoomable(true);
                                                                    }

                                                                    @Override
                                                                    public void onLoadCleared(@Nullable Drawable placeholder) {

                                                                    }
                                                                }
                                                        );
                                            }
                                        }, 500);
                                    } else if (attachment.type.equalsIgnoreCase("image") && isAnimatedFormat) {
                                        binding.loader.setVisibility(View.GONE);
                                        binding.mediaPicture.setVisibility(View.VISIBLE);
                                        if (Helper.isValidContextForGlide(requireActivity())) {
                                            binding.mediaPicture.setZoomable(true);
                                            Glide.with(requireActivity())
                                                    .load(url).into(binding.mediaPicture);
                                        }
                                    }
                                }

                                @Override
                                public void onLoadFailed(@Nullable Drawable errorDrawable) {
                                    if (binding == null || !isAdded() || getActivity() == null) {
                                        return;
                                    }
                                    scheduleStartPostponedTransition(binding.mediaPicture);
                                    SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(requireActivity());
                                    boolean autofetch = sharedpreferences.getBoolean(getString(R.string.SET_FETCH_REMOTE_MEDIA), false);
                                    if (autofetch) {
                                        attachment.url = attachment.remote_url;
                                        binding.loadRemote.setVisibility(View.GONE);
                                        binding.loader.setVisibility(View.GONE);
                                        Glide.with(requireActivity())
                                                .asDrawable()
                                                .dontTransform()
                                                .load(attachment.remote_url).into(
                                                        new CustomTarget<Drawable>() {
                                                            @Override
                                                            public void onResourceReady(@NonNull Drawable resource, Transition<? super Drawable> transition) {
                                                                if (binding == null || !isAdded() || getActivity() == null) {
                                                                    return;
                                                                }
                                                                Drawable scaledResource = MediaHelper.rescaleImageIfNeeded(requireActivity(), resource);
                                                                binding.mediaPicture.setImageDrawable(scaledResource);
                                                                binding.mediaPicture.setZoomable(true);
                                                            }

                                                            @Override
                                                            public void onLoadCleared(@Nullable Drawable placeholder) {
                                                            }
                                                        }
                                                );
                                    } else if (finalType1.equalsIgnoreCase("image")) {
                                        Toasty.error(requireActivity(), getString(R.string.toast_error_media), Toasty.LENGTH_SHORT).show();
                                        binding.loadRemote.setVisibility(View.VISIBLE);
                                        binding.loadRemote.setOnClickListener(v -> {
                                            attachment.url = attachment.remote_url;
                                            binding.loadRemote.setVisibility(View.GONE);
                                            binding.loader.setVisibility(View.GONE);
                                            Glide.with(requireActivity())
                                                    .asDrawable()
                                                    .dontTransform()
                                                    .load(attachment.remote_url).into(
                                                            new CustomTarget<Drawable>() {
                                                                @Override
                                                                public void onResourceReady(@NonNull Drawable resource, Transition<? super Drawable> transition) {
                                                                    if (binding == null || !isAdded() || getActivity() == null) {
                                                                        return;
                                                                    }
                                                                    Drawable scaledResource = MediaHelper.rescaleImageIfNeeded(requireActivity(), resource);
                                                                    binding.mediaPicture.setImageDrawable(scaledResource);
                                                                    binding.mediaPicture.setZoomable(true);
                                                                }

                                                                @Override
                                                                public void onLoadCleared(@Nullable Drawable placeholder) {
                                                                }
                                                            }
                                                    );
                                        });
                                    }

                                }

                                @Override
                                public void onLoadCleared(@Nullable Drawable placeholder) {

                                }
                            }
                    );
        }
        switch (type.toLowerCase()) {
            case "video", "audio", "gifv" -> {
                if (attachment.peertubeId != null) {
                    //It's a peertube video, we are fetching data
                    TimelinesVM timelinesVM = new ViewModelProvider(requireActivity()).get(TimelinesVM.class);
                    String finalType = type;
                    timelinesVM.getPeertubeVideo(attachment.peertubeHost, attachment.peertubeId).observe(requireActivity(), video -> {
                        if (video != null && video.streamingPlaylists != null && video.streamingPlaylists.size() > 0 && video.streamingPlaylists.get(0).playlistUrl != null) {
                            loadVideo(video.streamingPlaylists.get(0).playlistUrl, finalType);
                        } else if (video != null && video.files != null && video.files.size() > 0) {
                            loadVideo(video.files.get(0).fileUrl, finalType);
                        }
                    });
                } else {
                    loadVideo(url, type);
                }
            }
        }
    }

    public void translate() {
        if (attachment.translation == null) TranslateHelper.translate(
                requireContext(),
                attachment.description,
                ((MediaActivity) requireActivity()).getStatusLanguageForTranslation(),
                translated -> {
                    attachment.translation = translated;
                    String translatedMediaDescription = getString(R.string.cd_translated_media_description, attachment.translation);

                    binding.mediaPicture.setContentDescription(translatedMediaDescription);
                    ViewCompat.removeAccessibilityAction(binding.mediaPicture, mediaPictureTranslateAccessibilityActionId);

                    binding.mediaVideo.setContentDescription(translatedMediaDescription);
                    ViewCompat.removeAccessibilityAction(binding.mediaVideo, mediaVideoTranslateAccessibilityActionId);
                });
    }

    @androidx.annotation.OptIn(markerClass = androidx.media3.common.util.UnstableApi.class)
    private void loadVideo(String url, String type) {
        if (binding == null || !isAdded() || getActivity() == null || url == null) {
            return;
        }
        binding.pbarInf.setIndeterminate(false);
        binding.pbarInf.setScaleY(3f);
        binding.videoViewContainer.setVisibility(View.VISIBLE);
        Uri uri = Uri.parse(url);
        SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(requireActivity());
        int video_cache = sharedpreferences.getInt(getString(R.string.SET_VIDEO_CACHE), Helper.DEFAULT_VIDEO_CACHE_MB);
        DataSource.Factory dataSourceFactory;
        if (video_cache == 0) {
            dataSourceFactory = new DefaultDataSource.Factory(requireActivity());
        } else {
            dataSourceFactory = new CacheDataSourceFactory(requireActivity());
        }
        MediaItem mediaItem = new MediaItem.Builder().setUri(uri).build();
        MediaSource videoSource;
        if (url.endsWith(".m3u8")) {
            videoSource = new HlsMediaSource.Factory(dataSourceFactory)
                    .createMediaSource(mediaItem);
        } else {
            videoSource = new ProgressiveMediaSource.Factory(dataSourceFactory)
                    .createMediaSource(mediaItem);
        }
        player = new ExoPlayer.Builder(requireActivity()).build();
        if (type.equalsIgnoreCase("gifv")) {
            player.setRepeatMode(Player.REPEAT_MODE_ONE);
            binding.mediaVideo.setUseController(false);
        }
        binding.mediaVideo.setPlayer(player);
        binding.controls.setPlayer(player);
        setupExtraControls();
        binding.loader.setVisibility(View.GONE);
        binding.mediaPicture.setVisibility(View.GONE);
        player.setMediaSource(videoSource);
        player.prepare();
        player.setPlayWhenReady(visible);
        player.addListener(new Player.Listener() {
            @Override
            public void onPlayerError(@NonNull PlaybackException error) {
                Player.Listener.super.onPlayerError(error);
                SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(requireActivity());
                boolean autofetch = sharedpreferences.getBoolean(getString(R.string.SET_FETCH_REMOTE_MEDIA), false);
                if (autofetch) {
                    attachment.url = attachment.remote_url;
                    binding.loadRemote.setVisibility(View.GONE);
                    binding.loader.setVisibility(View.GONE);
                    loadVideo(attachment.remote_url, type);
                } else {
                    Toasty.error(requireActivity(), getString(R.string.toast_error_media), Toasty.LENGTH_SHORT).show();
                    binding.loadRemote.setVisibility(View.VISIBLE);
                    binding.loadRemote.setOnClickListener(v -> {
                        attachment.url = attachment.remote_url;
                        binding.loadRemote.setVisibility(View.GONE);
                        binding.loader.setVisibility(View.GONE);
                        loadVideo(attachment.remote_url, type);
                    });
                }
            }

        });
    }

    @Override
    public void onCreate(Bundle saveInstance) {
        super.onCreate(saveInstance);
    }


    @Override
    public void onPause() {
        super.onPause();
        visible = false;
        if (player != null) {
            player.setPlayWhenReady(false);
        }

    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        try {
            if (player != null) {
                player.release();
            }
        } catch (Exception ignored) {
        }
    }


    @Override
    public void onResume() {
        super.onResume();
        visible = true;
        if (player != null) {
            player.setPlayWhenReady(true);
        }
        if (slidrInterface == null) {
            slidrInterface = Slidr.replace(binding.mediaFragmentContainer, new SlidrConfig.Builder().sensitivity(1f)
                    .scrimColor(Color.BLACK)
                    .scrimStartAlpha(0.8f)
                    .scrimEndAlpha(0f)
                    .position(SlidrPosition.VERTICAL)
                    .velocityThreshold(2400)
                    .distanceThreshold(0.25f)
                    .edgeSize(0.18f)
                    .listener(new SlidrListener() {
                        @Override
                        public void onSlideStateChanged(int state) {

                        }

                        @Override
                        public void onSlideChange(float percent) {
                            if (percent < 0.70) {
                                binding.videoViewContainer.setVisibility(View.GONE);
                                binding.videoLayout.setVisibility(View.GONE);
                                try {
                                    ActivityCompat.finishAfterTransition(requireActivity());
                                } catch (Exception ignored) {
                                }
                            }
                        }

                        @Override
                        public void onSlideOpened() {

                        }

                        @Override
                        public boolean onSlideClosed() {
                            return false;
                        }
                    })
                    .build());
        }
    }

    private void scheduleStartPostponedTransition(final ImageView imageView) {
        imageView.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            @Override
            public boolean onPreDraw() {
                imageView.getViewTreeObserver().removeOnPreDrawListener(this);
                if (isAdded()) {
                    ActivityCompat.startPostponedEnterTransition(requireActivity());
                }
                return true;
            }
        });
    }

    private void setupExtraControls() {
        if (binding == null || player == null) {
            return;
        }
        ImageButton volumeIcon = binding.controls.findViewById(R.id.exo_volume_icon);
        Slider volumeSlider = binding.controls.findViewById(R.id.exo_volume_slider);
        TextView playbackSpeed = binding.controls.findViewById(R.id.exo_playback_speed);

        if (volumeSlider != null) {
            volumeSlider.setValue(currentVolume * 100);
            volumeSlider.addOnChangeListener((slider, value, fromUser) -> {
                if (fromUser && player != null) {
                    currentVolume = value / 100f;
                    player.setVolume(currentVolume);
                    updateVolumeIcon(volumeIcon);
                }
            });
        }

        if (volumeIcon != null) {
            volumeIcon.setOnClickListener(v -> {
                if (player == null || volumeSlider == null) {
                    return;
                }
                if (currentVolume > 0) {
                    currentVolume = 0f;
                } else {
                    currentVolume = 1.0f;
                }
                player.setVolume(currentVolume);
                volumeSlider.setValue(currentVolume * 100);
                updateVolumeIcon(volumeIcon);
            });
        }

        if (playbackSpeed != null) {
            updateSpeedText(playbackSpeed);
            playbackSpeed.setOnClickListener(v -> showSpeedMenu(playbackSpeed));
        }
    }

    private void updateVolumeIcon(ImageButton volumeIcon) {
        if (volumeIcon == null) {
            return;
        }
        if (currentVolume == 0) {
            volumeIcon.setImageResource(R.drawable.ic_baseline_volume_mute_24);
        } else {
            volumeIcon.setImageResource(R.drawable.ic_baseline_volume_up_24);
        }
    }

    private void updateSpeedText(TextView playbackSpeed) {
        if (playbackSpeed == null) {
            return;
        }
        if (currentSpeed == 1.0f) {
            playbackSpeed.setText(getString(R.string.normal));
        } else if (currentSpeed == (int) currentSpeed) {
            playbackSpeed.setText(String.format("%dx", (int) currentSpeed));
        } else {
            playbackSpeed.setText(String.format("%sx", currentSpeed));
        }
    }

    private void showSpeedMenu(TextView playbackSpeed) {
        if (!isAdded() || getContext() == null) {
            return;
        }
        PopupMenu popup = new PopupMenu(requireContext(), playbackSpeed);
        float[] speeds = {0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f};
        for (int i = 0; i < speeds.length; i++) {
            String label;
            if (speeds[i] == 1.0f) {
                label = getString(R.string.normal);
            } else if (speeds[i] == (int) speeds[i]) {
                label = String.format("%dx", (int) speeds[i]);
            } else {
                label = String.format("%sx", speeds[i]);
            }
            popup.getMenu().add(0, i, i, label);
        }
        popup.setOnMenuItemClickListener(item -> {
            int index = item.getItemId();
            if (index >= 0 && index < speeds.length && player != null) {
                currentSpeed = speeds[index];
                player.setPlaybackParameters(new PlaybackParameters(currentSpeed));
                updateSpeedText(playbackSpeed);
            }
            return true;
        });
        popup.show();
    }

    private void enableSliding(boolean enable) {
        if (enable && !swipeEnabled) {
            swipeEnabled = true;
            if (slidrInterface != null) {
                slidrInterface.unlock();
            }
        } else if (!enable && swipeEnabled) {
            if (slidrInterface != null) {
                slidrInterface.lock();
            }
            swipeEnabled = false;
        }
    }

}
