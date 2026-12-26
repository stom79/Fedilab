package app.fedilab.android.mastodon.activities;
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

import static androidx.navigation.ui.NavigationUI.setupActionBarWithNavController;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.MenuItem;
import android.view.View;
import android.view.inputmethod.InputMethodManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceGroup;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.color.MaterialColors;

import java.util.ArrayList;
import java.util.List;

import app.fedilab.android.R;
import app.fedilab.android.activities.MainActivity;
import app.fedilab.android.databinding.ActivitySettingsBinding;
import app.fedilab.android.mastodon.helper.settings.SettingsSearchEntry;
import app.fedilab.android.mastodon.helper.settings.SettingsSearchIndex;
import app.fedilab.android.mastodon.ui.drawer.SettingsSearchAdapter;

public class SettingsActivity extends BaseBarActivity {

    private ActivitySettingsBinding binding;
    private List<SettingsSearchEntry> searchResults;
    private SettingsSearchAdapter searchAdapter;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        NavController navController = Navigation.findNavController(this, R.id.fragment_container);
        AppBarConfiguration appBarConfiguration = new AppBarConfiguration.Builder().build();
        setupActionBarWithNavController(this, navController, appBarConfiguration);

        searchResults = new ArrayList<>();
        searchAdapter = new SettingsSearchAdapter(searchResults, this::onSearchResultClick);
        binding.searchResults.setLayoutManager(new LinearLayoutManager(this));
        binding.searchResults.setAdapter(searchAdapter);

        binding.searchSettings.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                String query = s.toString().trim();
                if (query.isEmpty()) {
                    binding.searchResults.setVisibility(View.GONE);
                    binding.noResults.setVisibility(View.GONE);
                } else {
                    List<SettingsSearchEntry> results = SettingsSearchIndex.search(SettingsActivity.this, query);
                    searchResults.clear();
                    searchResults.addAll(results);
                    searchAdapter.notifyDataSetChanged();
                    if (results.isEmpty()) {
                        binding.searchResults.setVisibility(View.GONE);
                        binding.noResults.setVisibility(View.VISIBLE);
                    } else {
                        binding.searchResults.setVisibility(View.VISIBLE);
                        binding.noResults.setVisibility(View.GONE);
                    }
                }
            }
        });
    }

    private void onSearchResultClick(SettingsSearchEntry entry) {
        binding.searchSettings.setText("");
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(binding.searchSettings.getWindowToken(), 0);
        }
        binding.searchSettings.clearFocus();
        binding.searchResults.setVisibility(View.GONE);
        binding.noResults.setVisibility(View.GONE);

        NavController navController = Navigation.findNavController(this, R.id.fragment_container);
        navController.popBackStack(R.id.FragmentSettingsCategories, false);
        navController.navigate(entry.getNavigationActionId());

        String preferenceKey = entry.getPreferenceKey();
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager().findFragmentById(R.id.fragment_container);
            if (navHostFragment != null) {
                List<Fragment> fragments = navHostFragment.getChildFragmentManager().getFragments();
                if (!fragments.isEmpty()) {
                    Fragment currentFragment = fragments.get(fragments.size() - 1);
                    if (currentFragment instanceof PreferenceFragmentCompat) {
                        PreferenceFragmentCompat prefFragment = (PreferenceFragmentCompat) currentFragment;
                        //Keys for types of notifications depend on the account
                        String key = prefFragment.findPreference(preferenceKey) != null ? preferenceKey : preferenceKey + MainActivity.currentUserID + MainActivity.currentInstance;
                        prefFragment.scrollToPreference(key);
                        new Handler(Looper.getMainLooper()).postDelayed(() -> highlightPreference(prefFragment, key), 200);
                    }
                }
            }
        }, 300);
    }

    private void highlightPreference(PreferenceFragmentCompat prefFragment, String preferenceKey) {
        Preference pref = prefFragment.findPreference(preferenceKey);
        RecyclerView listView = prefFragment.getListView();
        if (pref == null || listView == null || !(listView.getAdapter() instanceof PreferenceGroup.PreferencePositionCallback)) {
            return;
        }
        int position = ((PreferenceGroup.PreferencePositionCallback) listView.getAdapter()).getPreferenceAdapterPosition(pref);
        RecyclerView.ViewHolder viewHolder = listView.findViewHolderForAdapterPosition(position);
        if (viewHolder == null) {
            return;
        }
        View itemView = viewHolder.itemView;
        Drawable originalBackground = itemView.getBackground();
        int highlightColor = MaterialColors.getColor(itemView, com.google.android.material.R.attr.colorPrimaryContainer, Color.YELLOW);
        ValueAnimator animator = ValueAnimator.ofArgb(highlightColor, Color.TRANSPARENT);
        animator.setDuration(1500);
        animator.addUpdateListener(a -> itemView.setBackgroundColor((int) a.getAnimatedValue()));
        animator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                itemView.setBackground(originalBackground);
            }
        });
        animator.start();
    }

    @Override
    public boolean onSupportNavigateUp() {
        NavController navController = Navigation.findNavController(this, R.id.fragment_container);
        return navController.navigateUp() || super.onSupportNavigateUp();
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        NavController navController = Navigation.findNavController(this, R.id.fragment_container);
        if (item.getItemId() == android.R.id.home && navController.getCurrentDestination() != null && navController.getCurrentDestination().getId() == R.id.FragmentSettingsCategories) {
            finish();
        }
        return super.onOptionsItemSelected(item);
    }
}
