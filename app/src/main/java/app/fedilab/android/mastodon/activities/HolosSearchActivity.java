package app.fedilab.android.mastodon.activities;
/* Copyright 2026 Thomas Schneider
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

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Menu;
import android.view.MenuItem;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.SearchView;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentStatePagerAdapter;
import androidx.lifecycle.ViewModelProvider;
import androidx.viewpager.widget.ViewPager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.tabs.TabLayout;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;

import app.fedilab.android.BaseMainActivity;
import app.fedilab.android.BuildConfig;
import app.fedilab.android.R;
import app.fedilab.android.databinding.ActivityTrendsBinding;
import app.fedilab.android.mastodon.client.entities.app.CachedBundle;
import app.fedilab.android.mastodon.client.entities.app.Pinned;
import app.fedilab.android.mastodon.client.entities.app.PinnedTimeline;
import app.fedilab.android.mastodon.client.entities.app.Timeline;
import app.fedilab.android.mastodon.client.entities.holos.HolosSearchFilter;
import app.fedilab.android.mastodon.exception.DBException;
import app.fedilab.android.mastodon.helper.Helper;
import app.fedilab.android.mastodon.helper.HolosDiscoverHelper;
import app.fedilab.android.mastodon.ui.fragment.timeline.FragmentMastodonAccount;
import app.fedilab.android.mastodon.ui.fragment.timeline.FragmentMastodonTag;
import app.fedilab.android.mastodon.ui.fragment.timeline.FragmentMastodonTimeline;
import app.fedilab.android.mastodon.viewmodel.mastodon.ReorderVM;
import es.dmoral.toasty.Toasty;

public class HolosSearchActivity extends BaseBarActivity {

    private ActivityTrendsBinding binding;
    private String search;
    private Pinned pinned;
    private PinnedTimeline pinnedTimeline;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityTrendsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        Bundle b = getIntent().getExtras();
        if (b != null) {
            search = b.getString(Helper.ARG_SEARCH_KEYWORD, null);
        }
        if (search == null) {
            Toasty.error(HolosSearchActivity.this, getString(R.string.toast_error_search), Toasty.LENGTH_LONG).show();
            finish();
            return;
        }

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        setTitle(search);

        binding.searchTabLayout.addTab(binding.searchTabLayout.newTab().setText(getString(R.string.toots)));
        binding.searchTabLayout.addTab(binding.searchTabLayout.newTab().setText(getString(R.string.tags)));
        binding.searchTabLayout.addTab(binding.searchTabLayout.newTab().setText(getString(R.string.accounts)));
        binding.searchTabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                binding.trendsViewpager.setCurrentItem(tab.getPosition());
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
                Fragment fragment;
                if (binding.trendsViewpager.getAdapter() != null) {
                    fragment = (Fragment) binding.trendsViewpager.getAdapter().instantiateItem(binding.trendsViewpager, tab.getPosition());
                    if (fragment instanceof FragmentMastodonTimeline fragmentMastodonTimeline) {
                        fragmentMastodonTimeline.scrollToTop();
                    } else if (fragment instanceof FragmentMastodonTag fragmentMastodonTag) {
                        fragmentMastodonTag.scrollToTop();
                    } else if (fragment instanceof FragmentMastodonAccount fragmentMastodonAccount) {
                        fragmentMastodonAccount.scrollToTop();
                    }
                }
            }
        });

        binding.trendsViewpager.addOnPageChangeListener(new ViewPager.OnPageChangeListener() {
            @Override
            public void onPageScrolled(int position, float positionOffset, int positionOffsetPixels) {
            }

            @Override
            public void onPageSelected(int position) {
                TabLayout.Tab tab = binding.searchTabLayout.getTabAt(position);
                if (tab != null && !tab.isSelected())
                    tab.select();
            }

            @Override
            public void onPageScrollStateChanged(int state) {
            }
        });
        initPager();

        ReorderVM reorderVM = new ViewModelProvider(HolosSearchActivity.this).get(ReorderVM.class);
        reorderVM.getAllPinned().observe(HolosSearchActivity.this, pinned -> {
            if (pinned == null) {
                pinned = new Pinned();
                pinned.pinnedTimelines = new ArrayList<>();
            }
            this.pinned = pinned;
            checkPinned();
        });
    }

    private void initPager() {
        int currentItem = binding.trendsViewpager.getCurrentItem();
        binding.trendsViewpager.setAdapter(new ScreenSlidePagerAdapter(getSupportFragmentManager(), search));
        binding.trendsViewpager.setCurrentItem(currentItem);
    }

    private void checkPinned() {
        pinnedTimeline = null;
        if (pinned != null && pinned.pinnedTimelines != null) {
            for (PinnedTimeline pinnedTimeline : pinned.pinnedTimelines) {
                if (pinnedTimeline.type == Timeline.TimeLineEnum.HOLOS_DISCOVER && pinnedTimeline.holosSearchFilter != null && search.equalsIgnoreCase(pinnedTimeline.holosSearchFilter.query)) {
                    this.pinnedTimeline = pinnedTimeline;
                    break;
                }
            }
        }
        invalidateOptionsMenu();
    }

    private void redrawTopBar() {
        Bundle args = new Bundle();
        args.putBoolean(Helper.RECEIVE_REDRAW_TOPBAR, true);
        Intent intentBD = new Intent(Helper.BROADCAST_DATA);
        new CachedBundle(HolosSearchActivity.this).insertBundle(args, Helper.getCurrentAccount(HolosSearchActivity.this), bundleId -> {
            Bundle bundle = new Bundle();
            bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
            intentBD.putExtras(bundle);
            intentBD.setPackage(BuildConfig.APPLICATION_ID);
            sendBroadcast(intentBD);
        });
    }

    private void pinSearch() {
        HolosSearchFilter holosSearchFilter = HolosSearchFilter.fromPreferences(HolosSearchActivity.this, search);
        new Thread(() -> {
            try {
                Pinned storedPinned = new Pinned(HolosSearchActivity.this).getPinned(Helper.getCurrentAccount(HolosSearchActivity.this));
                boolean update = true;
                if (storedPinned == null) {
                    storedPinned = new Pinned();
                    storedPinned.pinnedTimelines = new ArrayList<>();
                    update = false;
                }
                PinnedTimeline newPinnedTimeline = new PinnedTimeline();
                newPinnedTimeline.type = Timeline.TimeLineEnum.HOLOS_DISCOVER;
                newPinnedTimeline.position = storedPinned.pinnedTimelines.size();
                newPinnedTimeline.displayed = true;
                newPinnedTimeline.holosSearchFilter = holosSearchFilter;
                storedPinned.pinnedTimelines.add(newPinnedTimeline);
                if (storedPinned.instance == null || storedPinned.user_id == null) {
                    storedPinned.instance = BaseMainActivity.currentInstance;
                    storedPinned.user_id = BaseMainActivity.currentUserID;
                }
                if (update) {
                    new Pinned(HolosSearchActivity.this).updatePinned(storedPinned);
                } else {
                    new Pinned(HolosSearchActivity.this).insertPinned(storedPinned);
                }
                Pinned finalPinned = storedPinned;
                Handler mainHandler = new Handler(Looper.getMainLooper());
                Runnable myRunnable = () -> {
                    pinned = finalPinned;
                    checkPinned();
                    redrawTopBar();
                };
                mainHandler.post(myRunnable);
            } catch (DBException e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void unpinSearch() {
        AlertDialog.Builder unpinConfirm = new MaterialAlertDialogBuilder(HolosSearchActivity.this);
        unpinConfirm.setMessage(getString(R.string.unpin_timeline_description));
        unpinConfirm.setNegativeButton(R.string.cancel, (dialog, which) -> dialog.dismiss());
        unpinConfirm.setPositiveButton(R.string.yes, (dialog, which) -> {
            pinned.pinnedTimelines.remove(pinnedTimeline);
            try {
                new Pinned(HolosSearchActivity.this).updatePinned(pinned);
            } catch (DBException e) {
                e.printStackTrace();
            }
            checkPinned();
            redrawTopBar();
            dialog.dismiss();
        });
        unpinConfirm.show();
    }

    @Override
    public boolean onCreateOptionsMenu(@NonNull Menu menu) {
        getMenuInflater().inflate(R.menu.menu_holos_search, menu);
        MenuItem pin = menu.findItem(R.id.action_add_timeline);
        if (pinned != null) {
            pin.setVisible(true);
            if (pinnedTimeline != null) {
                pin.setIcon(R.drawable.tag_pin_off);
                pin.setTitle(getString(R.string.holos_unpin_search));
            } else {
                pin.setIcon(R.drawable.tag_pin);
                pin.setTitle(getString(R.string.holos_pin_search));
            }
        }
        MenuItem searchItem = menu.findItem(R.id.action_search);
        SearchView searchView = (SearchView) searchItem.getActionView();
        if (searchView == null) {
            return true;
        }
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                if (query.trim().isEmpty()) {
                    return true;
                }
                search = query.trim();
                setTitle(search);
                searchItem.collapseActionView();
                initPager();
                checkPinned();
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                return false;
            }
        });
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NotNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        } else if (item.getItemId() == R.id.action_add_timeline) {
            if (pinnedTimeline != null) {
                unpinSearch();
            } else {
                pinSearch();
            }
            return true;
        } else if (item.getItemId() == R.id.action_filter) {
            HolosSearchFilter holosSearchFilter = HolosSearchFilter.fromPreferences(HolosSearchActivity.this, search);
            HolosDiscoverHelper.showFilterDialog(HolosSearchActivity.this, holosSearchFilter, () -> {
                holosSearchFilter.saveToPreferences(HolosSearchActivity.this);
                initPager();
            });
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @SuppressWarnings("deprecation")
    private static class ScreenSlidePagerAdapter extends FragmentStatePagerAdapter {

        private final String search;

        ScreenSlidePagerAdapter(FragmentManager fm, String search) {
            super(fm, BEHAVIOR_RESUME_ONLY_CURRENT_FRAGMENT);
            this.search = search;
        }

        @NotNull
        @Override
        public Fragment getItem(int position) {
            Bundle bundle = new Bundle();
            bundle.putSerializable(Helper.ARG_TIMELINE_TYPE, Timeline.TimeLineEnum.HOLOS_DISCOVER);
            bundle.putString(Helper.ARG_SEARCH_KEYWORD, search);
            Fragment fragment;
            if (position == 0) {
                fragment = new FragmentMastodonTimeline();
            } else if (position == 1) {
                fragment = new FragmentMastodonTag();
            } else {
                fragment = new FragmentMastodonAccount();
            }
            fragment.setArguments(bundle);
            return fragment;
        }

        @Override
        public int getCount() {
            return 3;
        }
    }
}
