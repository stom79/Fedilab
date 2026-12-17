package app.fedilab.android.ui.fragment;
/* Copyright 2021 Thomas Schneider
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

import static app.fedilab.android.activities.LoginActivity.apiLogin;
import static app.fedilab.android.activities.LoginActivity.client_idLogin;
import static app.fedilab.android.activities.LoginActivity.client_secretLogin;
import static app.fedilab.android.activities.LoginActivity.currentInstanceLogin;
import static app.fedilab.android.activities.LoginActivity.requestedAdmin;
import static app.fedilab.android.activities.LoginActivity.requestedSignUp;
import static app.fedilab.android.activities.LoginActivity.softwareLogin;

import android.os.Bundle;
import android.text.Editable;
import android.text.Html;
import android.text.SpannableStringBuilder;
import android.text.TextWatcher;
import android.text.method.LinkMovementMethod;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.Locale;

import app.fedilab.android.R;
import app.fedilab.android.databinding.FragmentLoginRegisterMastodonBinding;
import app.fedilab.android.mastodon.client.entities.api.InstanceV2;
import app.fedilab.android.mastodon.client.entities.app.Account;
import app.fedilab.android.mastodon.helper.Helper;
import app.fedilab.android.mastodon.helper.MastodonHelper;
import app.fedilab.android.mastodon.helper.SpannableHelper;
import app.fedilab.android.mastodon.viewmodel.mastodon.AccountsVM;
import app.fedilab.android.mastodon.viewmodel.mastodon.AppsVM;
import app.fedilab.android.mastodon.viewmodel.mastodon.InstancesVM;
import app.fedilab.android.mastodon.viewmodel.mastodon.NodeInfoVM;
import app.fedilab.android.mastodon.viewmodel.mastodon.OauthVM;
import es.dmoral.toasty.Toasty;

public class FragmentLoginRegisterMastodon extends Fragment {


    private FragmentLoginRegisterMastodonBinding binding;
    private NodeInfoVM nodeInfoVM;
    private boolean oauthSignUp;

    public static void startOauthSignUp(FragmentActivity activity, String instance) {
        AppsVM appsVM = new ViewModelProvider(activity).get(AppsVM.class);
        appsVM.createApp(instance, activity.getString(R.string.app_name), Helper.REDIRECT_CONTENT_WEB, Helper.OAUTH_SCOPES, Helper.WEBSITE_VALUE).observe(activity, app -> {
            if (app != null) {
                currentInstanceLogin = instance;
                client_idLogin = app.client_id;
                client_secretLogin = app.client_secret;
                apiLogin = Account.API.MASTODON;
                softwareLogin = "MASTODON";
                requestedAdmin = false;
                requestedSignUp = true;
                Helper.openBrowser(activity, MastodonHelper.authorizeURL(instance, app.client_id, false) + "&prompt=create");
            } else {
                Toasty.error(activity, activity.getString(R.string.client_error), Toasty.LENGTH_SHORT).show();
            }
        });
    }

    private void setFormVisibility(int visibility) {
        binding.loginUsernameLayout.setVisibility(visibility);
        binding.loginEmailLayout.setVisibility(visibility);
        binding.loginPasswordLayout.setVisibility(visibility);
        binding.loginPasswordConfirmLayout.setVisibility(visibility);
        binding.agreement.setVisibility(visibility);
    }

    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {

        Bundle args = getArguments();
        String instance = null;
        if (args != null) {
            instance = args.getString("instance", null);
        }

        binding = FragmentLoginRegisterMastodonBinding.inflate(inflater, container, false);
        View root = binding.getRoot();

        nodeInfoVM = new ViewModelProvider(requireActivity()).get(NodeInfoVM.class);
        if (instance != null) {
            binding.loginInstance.setText(instance.trim());
            binding.loginInstance.setEnabled(false);
            String tos = getString(R.string.tos);
            String serverrules = getString(R.string.server_rules);
            String content_agreement = getString(R.string.agreement_check,
                    "<a href='https://" + instance + "/about/more' >" + serverrules + "</a>",
                    "<a href='https://" + instance + "/terms' >" + tos + "</a>"
            );
            binding.agreement.setMovementMethod(LinkMovementMethod.getInstance());
            binding.agreement.setText(Html.fromHtml(content_agreement));
        } else {
            binding.agreement.setText(getString(R.string.agreement_check, getString(R.string.server_rules), getString(R.string.tos)));
            binding.loginInstance.setOnFocusChangeListener((v, hasFocus) -> {
                if (!hasFocus) {
                    nodeInfoVM.getNodeInfo(binding.loginInstance.getText().toString().trim()).observe(requireActivity(), nodeInfo -> {
                        if (nodeInfo != null) {
                            String tos = getString(R.string.tos);
                            String serverrules = getString(R.string.server_rules);
                            String content_agreement = getString(R.string.agreement_check,
                                    "<a href='https://" + binding.loginInstance.getText() + "/about/more' >" + serverrules + "</a>",
                                    "<a href='https://" + binding.loginInstance.getText() + "/terms' >" + tos + "</a>"
                            );
                            binding.agreement.setMovementMethod(LinkMovementMethod.getInstance());
                            binding.agreement.setText(Html.fromHtml(content_agreement));
                        } else {
                            binding.loginInstanceLayout.setError(getString(R.string.instance_not_valid));
                        }
                    });
                    String typedInstance = binding.loginInstance.getText().toString().trim();
                    if (typedInstance.isEmpty()) {
                        return;
                    }
                    binding.loader.setVisibility(View.VISIBLE);
                    binding.signup.setEnabled(false);
                    new ViewModelProvider(requireActivity()).get(InstancesVM.class).getInstanceV2(typedInstance).observe(requireActivity(), instanceV2 -> {
                        if (binding == null || !isAdded() || getActivity() == null) {
                            return;
                        }
                        binding.loader.setVisibility(View.GONE);
                        binding.signup.setEnabled(true);
                        if (!typedInstance.equals(binding.loginInstance.getText().toString().trim())) {
                            return;
                        }
                        InstanceV2.Registrations registrations = instanceV2 != null ? instanceV2.registrations : null;
                        boolean closed = registrations != null && Boolean.FALSE.equals(registrations.enabled);
                        oauthSignUp = !closed && registrations != null && registrations.oauth;
                        setFormVisibility(oauthSignUp || closed ? View.GONE : View.VISIBLE);
                        binding.signup.setVisibility(closed ? View.GONE : View.VISIBLE);
                        binding.invitation.setVisibility(!closed && registrations != null && registrations.approvalRequired ? View.VISIBLE : View.GONE);
                        if (closed) {
                            binding.errorMessage.setText(registrations.message != null ? SpannableHelper.trimSpannable(new SpannableStringBuilder(Html.fromHtml(registrations.message))) : getString(R.string.registrations_closed));
                            binding.errorMessage.setMovementMethod(LinkMovementMethod.getInstance());
                            binding.errorMessage.setVisibility(View.VISIBLE);
                        } else {
                            binding.errorMessage.setVisibility(View.GONE);
                        }
                    });
                }
            });
            binding.loginInstance.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                }

                @Override
                public void afterTextChanged(Editable s) {
                    oauthSignUp = false;
                    setFormVisibility(View.VISIBLE);
                    binding.signup.setVisibility(View.VISIBLE);
                    binding.invitation.setVisibility(View.GONE);
                    binding.errorMessage.setVisibility(View.GONE);
                }
            });
        }

        binding.signup.setOnClickListener(v -> {
            if (oauthSignUp) {
                startOauthSignUp(requireActivity(), binding.loginInstance.getText().toString().trim());
                return;
            }
            boolean error = false;
            binding.loginUsernameLayout.setError(null);
            binding.loginEmailLayout.setError(null);
            binding.loginInstanceLayout.setError(null);
            binding.loginPasswordLayout.setError(null);
            binding.loginPasswordConfirmLayout.setError(null);

            if (binding.loginUsername.getText().toString().trim().length() == 0) {
                binding.loginUsernameLayout.setError(getString(R.string.cannot_be_empty));
                error = true;
            }
            if (binding.loginEmail.getText().toString().trim().length() == 0) {
                binding.loginEmailLayout.setError(getString(R.string.cannot_be_empty));
                error = true;
            }
            if (binding.loginInstance.getText().toString().trim().length() == 0) {
                binding.loginInstanceLayout.setError(getString(R.string.cannot_be_empty));
                error = true;
            } else {

                nodeInfoVM.getNodeInfo(binding.loginInstance.getText().toString()).observe(requireActivity(), nodeInfo -> {
                    if (nodeInfo == null || (nodeInfo.software.name.trim().toLowerCase().compareTo("mastodon") != 0 && nodeInfo.software.name.trim().toLowerCase().compareTo("pleroma") != 0)) {
                        binding.loginInstanceLayout.setError(getString(R.string.instance_not_valid));
                    }
                });
            }
            if (binding.loginPassword.getText().toString().trim().length() == 0) {
                binding.loginPasswordLayout.setError(getString(R.string.cannot_be_empty));
                error = true;
            }

            if (!binding.loginPassword.getText().toString().trim().equals(binding.loginPasswordConfirm.getText().toString().trim())) {
                binding.loginPasswordConfirmLayout.setError(getString(R.string.password_error));
                error = true;
            }
            if (binding.loginPassword.getText().toString().trim().length() < 8) {
                binding.loginPasswordLayout.setError(getString(R.string.password_too_short));
                error = true;
            }
            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(binding.loginEmail.getText().toString().trim()).matches()) {
                binding.loginEmailLayout.setError(getString(R.string.email_error));
                error = true;
            }
            if (binding.loginUsername.getText() == null || binding.loginUsername.getText().toString().trim().length() == 0) {
                binding.loginUsernameLayout.setError(getString(R.string.cannot_be_empty));
                error = true;
            }
            if (binding.loginUsername.getText().toString().matches("[a-zA-Z0-9_]")) {
                binding.loginUsernameLayout.setError(getString(R.string.username_error));
                error = true;
            }

            if (error) {
                return;
            }
            String registerInstance = binding.loginInstance.getText().toString().trim();
            AppsVM appsVM = new ViewModelProvider(requireActivity()).get(AppsVM.class);
            appsVM.createApp(registerInstance, getString(R.string.app_name),
                    Helper.REDIRECT_CONTENT_WEB,
                    Helper.OAUTH_SCOPES,
                    Helper.WEBSITE_VALUE
            ).observe(requireActivity(), app -> {
                OauthVM oauthVM = new ViewModelProvider(requireActivity()).get(OauthVM.class);
                oauthVM.createToken(registerInstance, "client_credentials", app.client_id, app.client_secret, null, Helper.APP_OAUTH_SCOPES, null)
                        .observe(requireActivity(), tokenObj -> {
                            AccountsVM accountsVM = new ViewModelProvider(requireActivity()).get(AccountsVM.class);
                            accountsVM.registerAccount(
                                    registerInstance,
                                    tokenObj.token_type + " " + tokenObj.access_token,
                                    binding.loginUsername.getText().toString().trim(),
                                    binding.loginEmail.getText().toString().trim(),
                                    binding.loginPassword.getText().toString().trim(),
                                    binding.agreement.isChecked(),
                                    Locale.getDefault().getLanguage(), null
                            ).observe(requireActivity(), token -> {
                                if (token != null) {
                                    AlertDialog.Builder dialogBuilder = new MaterialAlertDialogBuilder(requireActivity());
                                    dialogBuilder.setCancelable(false);
                                    dialogBuilder.setPositiveButton(R.string.validate, (dialog, which) -> {
                                        dialog.dismiss();
                                        requireActivity().onBackPressed();
                                        requireActivity().onBackPressed();
                                    });
                                    AlertDialog alertDialog = dialogBuilder.create();
                                    alertDialog.setTitle(getString(R.string.account_created));
                                    alertDialog.setMessage(getString(R.string.account_created_message, registerInstance));
                                    alertDialog.show();
                                    //Revoke the current token as we will not use it immediately.
                                    oauthVM.revokeToken(registerInstance, tokenObj.token_type + " " + tokenObj.access_token, app.client_id, app.client_secret);
                                }

                            });
                        });


            });

        });
        return root;
    }
}