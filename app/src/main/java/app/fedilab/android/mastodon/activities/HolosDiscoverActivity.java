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
import android.view.Menu;
import android.view.MenuItem;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.SearchView;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentStatePagerAdapter;
import androidx.viewpager.widget.ViewPager;

import com.google.android.material.tabs.TabLayout;

import org.jetbrains.annotations.NotNull;

import app.fedilab.android.R;
import app.fedilab.android.databinding.ActivityTrendsBinding;
import app.fedilab.android.mastodon.client.entities.app.Timeline;
import app.fedilab.android.mastodon.client.entities.holos.HolosSearchFilter;
import app.fedilab.android.mastodon.helper.Helper;
import app.fedilab.android.mastodon.helper.HolosDiscoverHelper;
import app.fedilab.android.mastodon.ui.fragment.timeline.FragmentMastodonAccount;
import app.fedilab.android.mastodon.ui.fragment.timeline.FragmentMastodonLink;
import app.fedilab.android.mastodon.ui.fragment.timeline.FragmentMastodonTag;
import app.fedilab.android.mastodon.ui.fragment.timeline.FragmentMastodonTimeline;

public class HolosDiscoverActivity extends BaseBarActivity {

    private ActivityTrendsBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityTrendsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        binding.searchTabLayout.addTab(binding.searchTabLayout.newTab().setText(getString(R.string.toots)));
        binding.searchTabLayout.addTab(binding.searchTabLayout.newTab().setText(getString(R.string.tags)));
        binding.searchTabLayout.addTab(binding.searchTabLayout.newTab().setText(getString(R.string.accounts)));
        binding.searchTabLayout.addTab(binding.searchTabLayout.newTab().setText(getString(R.string.links)));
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
                    } else if (fragment instanceof FragmentMastodonLink fragmentMastodonLink) {
                        fragmentMastodonLink.scrollToTop();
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
    }

    private void initPager() {
        int currentItem = binding.trendsViewpager.getCurrentItem();
        binding.trendsViewpager.setAdapter(new ScreenSlidePagerAdapter(getSupportFragmentManager()));
        binding.trendsViewpager.setCurrentItem(currentItem);
    }

    @Override
    public boolean onCreateOptionsMenu(@NonNull Menu menu) {
        getMenuInflater().inflate(R.menu.menu_holos_discover, menu);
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
                Intent intent = new Intent(HolosDiscoverActivity.this, HolosSearchActivity.class);
                intent.putExtra(Helper.ARG_SEARCH_KEYWORD, query.trim());
                startActivity(intent);
                searchItem.collapseActionView();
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
        } else if (item.getItemId() == R.id.action_language) {
            HolosSearchFilter holosSearchFilter = HolosSearchFilter.fromPreferences(HolosDiscoverActivity.this, null);
            HolosDiscoverHelper.showLanguageDialog(HolosDiscoverActivity.this, holosSearchFilter.language, (code, name) -> {
                holosSearchFilter.language = code;
                holosSearchFilter.saveToPreferences(HolosDiscoverActivity.this);
                initPager();
            });
            return true;
        } else if (item.getItemId() == R.id.action_filter) {
            HolosSearchFilter holosSearchFilter = HolosSearchFilter.fromPreferences(HolosDiscoverActivity.this, null);
            HolosDiscoverHelper.showFilterDialog(HolosDiscoverActivity.this, holosSearchFilter, () -> {
                holosSearchFilter.saveToPreferences(HolosDiscoverActivity.this);
                initPager();
            });
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @SuppressWarnings("deprecation")
    private static class ScreenSlidePagerAdapter extends FragmentStatePagerAdapter {

        ScreenSlidePagerAdapter(FragmentManager fm) {
            super(fm, BEHAVIOR_RESUME_ONLY_CURRENT_FRAGMENT);
        }

        @NotNull
        @Override
        public Fragment getItem(int position) {
            Bundle bundle = new Bundle();
            bundle.putSerializable(Helper.ARG_TIMELINE_TYPE, Timeline.TimeLineEnum.HOLOS_DISCOVER);
            Fragment fragment;
            if (position == 0) {
                fragment = new FragmentMastodonTimeline();
            } else if (position == 1) {
                fragment = new FragmentMastodonTag();
            } else if (position == 2) {
                fragment = new FragmentMastodonAccount();
            } else {
                fragment = new FragmentMastodonLink();
            }
            fragment.setArguments(bundle);
            return fragment;
        }

        @Override
        public int getCount() {
            return 4;
        }
    }
}
