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

import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;

import java.util.ArrayList;
import java.util.List;

import app.fedilab.android.databinding.ActivityFollowedThreadsBinding;
import app.fedilab.android.mastodon.client.entities.app.BaseAccount;
import app.fedilab.android.mastodon.client.entities.app.FollowedThread;
import app.fedilab.android.mastodon.exception.DBException;
import app.fedilab.android.mastodon.helper.Helper;
import app.fedilab.android.mastodon.ui.drawer.FollowedThreadAdapter;


public class FollowedThreadActivity extends BaseBarActivity {


    private ActivityFollowedThreadsBinding binding;
    private List<FollowedThread> followedThreads;
    private FollowedThreadAdapter followedThreadAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityFollowedThreadsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }
        followedThreads = new ArrayList<>();
        followedThreadAdapter = new FollowedThreadAdapter(followedThreads);
        binding.recyclerView.setLayoutManager(new LinearLayoutManager(FollowedThreadActivity.this));
        binding.recyclerView.setAdapter(followedThreadAdapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadFollowedThreads();
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void loadFollowedThreads() {
        BaseAccount account = Helper.getCurrentAccount(FollowedThreadActivity.this);
        if (account == null) {
            finish();
            return;
        }
        new Thread(() -> {
            try {
                List<FollowedThread> threads = new FollowedThread(FollowedThreadActivity.this).getThreads(account, false);
                runOnUiThread(() -> {
                    int size = followedThreads.size();
                    followedThreads.clear();
                    followedThreadAdapter.notifyItemRangeRemoved(0, size);
                    followedThreads.addAll(threads);
                    followedThreadAdapter.notifyItemRangeInserted(0, threads.size());
                    binding.notContent.setVisibility(threads.isEmpty() ? View.VISIBLE : View.GONE);
                });
            } catch (DBException e) {
                e.printStackTrace();
            }
        }).start();
    }
}
