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

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.ViewModelStoreOwner;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import app.fedilab.android.BaseMainActivity;
import app.fedilab.android.R;
import app.fedilab.android.activities.MainActivity;
import app.fedilab.android.databinding.ActivityFiltersBinding;
import app.fedilab.android.databinding.PopupAddFilterBinding;
import app.fedilab.android.mastodon.client.entities.api.Filter;
import app.fedilab.android.mastodon.client.entities.api.FilterStatus;
import app.fedilab.android.mastodon.helper.MastodonHelper;
import app.fedilab.android.mastodon.ui.drawer.FilterAdapter;
import app.fedilab.android.mastodon.ui.drawer.FilteredStatusAdapter;
import app.fedilab.android.mastodon.ui.drawer.KeywordAdapter;
import app.fedilab.android.mastodon.viewmodel.mastodon.FiltersVM;

public class FilterActivity extends BaseBarActivity implements FilterAdapter.Delete {

    private ActivityFiltersBinding binding;
    private List<Filter> filterList;
    private FilterAdapter filterAdapter;

    /**
     * Method that allows to add or edit filter depending if Filter passing into params is null (null = insertion)
     *
     * @param context  - Context
     * @param filter   - {@link Filter}
     * @param listener - {@link FilterAdapter.FilterAction}
     */
    public static void addEditFilter(Context context, Filter filter, FilterAdapter.FilterAction listener) {
        addEditFilter(context, filter, listener, null);
    }

    public static void addEditFilter(Context context, Filter filter, FilterAdapter.FilterAction listener, Runnable onDismiss) {
        AlertDialog.Builder dialogBuilder = new MaterialAlertDialogBuilder(context);
        PopupAddFilterBinding popupAddFilterBinding = PopupAddFilterBinding.inflate(LayoutInflater.from(context));
        FiltersVM filtersVM = new ViewModelProvider((ViewModelStoreOwner) context).get(FiltersVM.class);
        dialogBuilder.setView(popupAddFilterBinding.getRoot());
        ArrayAdapter<CharSequence> adapterResize = ArrayAdapter.createFromResource(Objects.requireNonNull(context),
                R.array.filter_expire, android.R.layout.simple_spinner_dropdown_item);
        popupAddFilterBinding.filterExpire.setAdapter(adapterResize);
        final int[] expire = {-1};
        Filter.FilterParams filterParams = new Filter.FilterParams();
        popupAddFilterBinding.filterExpire.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent1, View view, int position1, long id) {
                switch (position1) {
                    case 0 -> expire[0] = -1;
                    case 1 -> expire[0] = 1800;
                    case 2 -> expire[0] = 3600;
                    case 3 -> expire[0] = 21600;
                    case 4 -> expire[0] = 43200;
                    case 5 -> expire[0] = 86400;
                    case 6 -> expire[0] = 604800;
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent1) {
            }
        });


        if (filter != null) {

            filterParams.filter_action = filter.filter_action;
            filterParams.title = filter.title;
            // filterParams.expires_in = filter.expires_at;
            filterParams.context = filter.context;
            filterParams.id = filter.id;
            if (filter.keywords != null && filter.keywords.size() > 0) {
                filterParams.keywords = new ArrayList<>();
                for (Filter.KeywordsAttributes keywordsAttributes : filter.keywords) {
                    Filter.KeywordsParams keywordsParams = new Filter.KeywordsParams();
                    keywordsParams._destroy = null;
                    keywordsParams.id = keywordsAttributes.id;
                    keywordsParams.keyword = keywordsAttributes.keyword;
                    keywordsParams.whole_word = keywordsAttributes.whole_word;
                    filterParams.keywords.add(keywordsParams);
                }
            }

            popupAddFilterBinding.addTitle.setText(filter.title);
            if (filter.context != null) {
                for (String val : filter.context) {
                    switch (val) {
                        case "home" -> popupAddFilterBinding.contextHome.setChecked(true);
                        case "public" -> popupAddFilterBinding.contextPublic.setChecked(true);
                        case "notifications" ->
                                popupAddFilterBinding.contextNotification.setChecked(true);
                        case "thread" -> popupAddFilterBinding.contextConversation.setChecked(true);
                        case "account" -> popupAddFilterBinding.contextProfiles.setChecked(true);
                    }
                }
            }
            if (filter.filter_action.equalsIgnoreCase("warn")) {
                popupAddFilterBinding.actionHide.setChecked(true);
                popupAddFilterBinding.actionRemove.setChecked(false);
            } else if (filter.filter_action.equalsIgnoreCase("blur")) {
                popupAddFilterBinding.actionBlur.setChecked(true);
                popupAddFilterBinding.actionRemove.setChecked(false);
            } else {
                popupAddFilterBinding.actionHide.setChecked(false);
                popupAddFilterBinding.actionRemove.setChecked(true);
            }
        }
        if (MastodonHelper.getApiVersion(BaseMainActivity.instanceInfo) >= 6 || popupAddFilterBinding.actionBlur.isChecked()) {
            popupAddFilterBinding.actionBlurContainer.setVisibility(View.VISIBLE);
        }
        if (filterParams.keywords == null) {
            filterParams.keywords = new ArrayList<>();
        }

        KeywordAdapter keywordAdapter = new KeywordAdapter(filterParams.keywords);
        popupAddFilterBinding.lvKeywords.setAdapter(keywordAdapter);
        popupAddFilterBinding.lvKeywords.setNestedScrollingEnabled(false);
        popupAddFilterBinding.lvKeywords.setLayoutManager(new LinearLayoutManager(context));

        // Setup filtered statuses list
        if (filter != null && filter.statuses != null && !filter.statuses.isEmpty()) {
            popupAddFilterBinding.filteredStatusesContainer.setVisibility(View.VISIBLE);
            FilteredStatusAdapter filteredStatusAdapter = new FilteredStatusAdapter(filter.statuses, null);
            filteredStatusAdapter.setDeleteListener((filterStatus, position) -> {
                new MaterialAlertDialogBuilder(context)
                        .setTitle(R.string.delete)
                        .setMessage(filterStatus.status_id)
                        .setNegativeButton(R.string.cancel, (dialog, which) -> dialog.dismiss())
                        .setPositiveButton(R.string.delete, (dialog, which) -> {
                            filtersVM.removeStatusFromFilter(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, filterStatus.id);
                            filteredStatusAdapter.removeItem(position);
                            if (filter.statuses.isEmpty()) {
                                popupAddFilterBinding.filteredStatusesContainer.setVisibility(View.GONE);
                            }
                        })
                        .show();
            });
            popupAddFilterBinding.lvFilteredStatuses.setAdapter(filteredStatusAdapter);
            popupAddFilterBinding.lvFilteredStatuses.setNestedScrollingEnabled(false);
            popupAddFilterBinding.lvFilteredStatuses.setLayoutManager(new LinearLayoutManager(context));
        }

        popupAddFilterBinding.addKeyword.setOnClickListener(v -> {
            Filter.KeywordsParams keywordsParams = new Filter.KeywordsParams();
            keywordsParams.whole_word = true;
            filterParams.keywords.add(keywordsParams);
            keywordAdapter.notifyItemInserted(filterParams.keywords.size() - 1);
        });

        popupAddFilterBinding.actionRemove.setOnClickListener(v -> {
            popupAddFilterBinding.actionHide.setChecked(false);
            popupAddFilterBinding.actionBlur.setChecked(false);
            popupAddFilterBinding.actionRemove.setChecked(true);
        });
        popupAddFilterBinding.actionHide.setOnClickListener(v -> {
            popupAddFilterBinding.actionRemove.setChecked(false);
            popupAddFilterBinding.actionBlur.setChecked(false);
            popupAddFilterBinding.actionHide.setChecked(true);
        });
        popupAddFilterBinding.actionBlur.setOnClickListener(v -> {
            popupAddFilterBinding.actionRemove.setChecked(false);
            popupAddFilterBinding.actionHide.setChecked(false);
            popupAddFilterBinding.actionBlur.setChecked(true);
        });

        AlertDialog alertDialog = dialogBuilder.setPositiveButton(R.string.validate, null)
                .setNegativeButton(R.string.cancel, null).create();

        alertDialog.setOnShowListener(dialogInterface -> {

            Button button = alertDialog.getButton(AlertDialog.BUTTON_POSITIVE);
            button.setOnClickListener(view -> {

                boolean canBeSent = true;
                for (int i = 0; i < filterParams.keywords.size(); i++) {
                    if (filterParams.keywords.get(i).keyword == null || (filterParams.keywords.get(i).keyword.trim().isEmpty() && filterParams.keywords.get(i)._destroy != null && !filterParams.keywords.get(i)._destroy)) {
                        canBeSent = false;
                    }
                }
                if (Objects.requireNonNull(popupAddFilterBinding.addTitle.getText()).toString().trim().isEmpty()) {
                    popupAddFilterBinding.addTitle.setError(context.getString(R.string.cannot_be_empty));
                    canBeSent = false;
                }
                if (!popupAddFilterBinding.contextConversation.isChecked() && !popupAddFilterBinding.contextHome.isChecked() && !popupAddFilterBinding.contextPublic.isChecked() && !popupAddFilterBinding.contextNotification.isChecked() && !popupAddFilterBinding.contextProfiles.isChecked()) {
                    popupAddFilterBinding.contextDescription.setError(context.getString(R.string.cannot_be_empty));
                    canBeSent = false;
                }
                if (canBeSent) {
                    filterParams.context = new ArrayList<>();
                    if (popupAddFilterBinding.contextHome.isChecked())
                        filterParams.context.add("home");
                    if (popupAddFilterBinding.contextPublic.isChecked())
                        filterParams.context.add("public");
                    if (popupAddFilterBinding.contextNotification.isChecked())
                        filterParams.context.add("notifications");
                    if (popupAddFilterBinding.contextConversation.isChecked())
                        filterParams.context.add("thread");
                    if (popupAddFilterBinding.contextProfiles.isChecked())
                        filterParams.context.add("account");
                    if (expire[0] != -1) {
                        filterParams.expires_in = (long) expire[0];
                    } else {
                        filterParams.expires_in = null;
                    }
                    filterParams.title = popupAddFilterBinding.addTitle.getText().toString().trim();
                    if (popupAddFilterBinding.actionRemove.isChecked()) {
                        filterParams.filter_action = "hide";
                    } else if (popupAddFilterBinding.actionBlur.isChecked()) {
                        filterParams.filter_action = "blur";
                    } else {
                        filterParams.filter_action = "warn";
                    }
                    if (filterParams.id != null) {
                        filtersVM.editFilter(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, filterParams)
                                .observe((LifecycleOwner) context, listener::callback);
                    } else {
                        filtersVM.addFilter(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, filterParams)
                                .observe((LifecycleOwner) context, listener::callback);
                    }
                    alertDialog.dismiss();
                }
            });
            Button buttonCancel = alertDialog.getButton(AlertDialog.BUTTON_NEGATIVE);
            buttonCancel.setOnClickListener(view -> alertDialog.dismiss());
        });
        alertDialog.setTitle(context.getString(R.string.action_update_filter));
        alertDialog.setOnDismissListener(dialogInterface -> {
            //Hide keyboard
            InputMethodManager imm = (InputMethodManager) context.getSystemService(INPUT_METHOD_SERVICE);
            imm.hideSoftInputFromWindow(popupAddFilterBinding.addTitle.getWindowToken(), 0);
            if (onDismiss != null) {
                onDismiss.run();
            }
        });
        if (alertDialog.getWindow() != null) {
            alertDialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        }
        alertDialog.show();
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityFiltersBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        filterList = new ArrayList<>();
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        FiltersVM filtersVM = new ViewModelProvider(FilterActivity.this).get(FiltersVM.class);
        filtersVM.getFilters(BaseMainActivity.currentInstance, BaseMainActivity.currentToken)
                .observe(FilterActivity.this, filters -> {
                    BaseMainActivity.mainFilters = filters;
                    if (filters != null && filters.size() > 0) {
                        filterList.addAll(filters);
                        filterAdapter = new FilterAdapter(filterList);
                        filterAdapter.delete = this;
                        binding.lvFilters.setAdapter(filterAdapter);
                        binding.lvFilters.setLayoutManager(new LinearLayoutManager(FilterActivity.this));
                    } else {
                        binding.lvFilters.setVisibility(View.GONE);
                        binding.noAction.setVisibility(View.VISIBLE);
                    }
                });

        binding.addFilter.setOnClickListener(v -> addEditFilter(FilterActivity.this, null, filter -> {
            if (filter != null) {
                if (MainActivity.mainFilters == null) {
                    MainActivity.mainFilters = new ArrayList<>();
                }
                filterList.add(0, filter);
                MainActivity.mainFilters.add(filter);
                if (filterAdapter != null) {
                    filterAdapter.notifyItemInserted(0);
                } else {
                    filterAdapter = new FilterAdapter(filterList);
                    filterAdapter.delete = FilterActivity.this;
                    binding.lvFilters.setAdapter(filterAdapter);
                    binding.lvFilters.setLayoutManager(new LinearLayoutManager(FilterActivity.this));
                }
                binding.lvFilters.setVisibility(View.VISIBLE);
                binding.noAction.setVisibility(View.GONE);
            }
        }));

    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public void allFiltersDeleted() {
        binding.lvFilters.setVisibility(View.GONE);
        binding.noAction.setVisibility(View.VISIBLE);
    }
}
