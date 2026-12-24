package com.timecapsule.app.presentation.archive;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.google.android.material.tabs.TabLayout;
import com.timecapsule.app.databinding.FragmentArchiveBinding;
import com.timecapsule.app.di.ServiceLocator;
import com.timecapsule.app.domain.model.Memory;
import com.timecapsule.app.domain.model.MemoryDraft;
import com.timecapsule.app.domain.model.Result;
import com.timecapsule.app.presentation.discover.MemoryCardAdapter;
import com.timecapsule.app.presentation.memory.MemoryDetailActivity;
import java.util.List;

public class ArchiveFragment extends Fragment {
    private FragmentArchiveBinding binding;
    private ArchiveViewModel viewModel;
    private MemoryCardAdapter memoryAdapter;
    private DraftAdapter draftAdapter;
    private String creatorName = "Explorer";
    private int currentTab = 0;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentArchiveBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(ArchiveViewModel.class);

        ServiceLocator.getInstance().getAuthRepository().fetchCurrentUserProfile().observe(getViewLifecycleOwner(), res -> {
            if (res.status == Result.Status.SUCCESS && res.data != null) {
                creatorName = res.data.isAnonymousDisplay() ? "Anonymous Explorer" : res.data.getDisplayName();
            }
        });

        memoryAdapter = new MemoryCardAdapter(memory -> {
            Intent intent = new Intent(requireContext(), MemoryDetailActivity.class);
            intent.putExtra(MemoryDetailActivity.EXTRA_MEMORY_ID, memory.getMemoryId());
            startActivity(intent);
        });
        binding.rvArchiveMemories.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvArchiveMemories.setAdapter(memoryAdapter);

        draftAdapter = new DraftAdapter(new DraftAdapter.OnDraftActionListener() {
            @Override
            public void onRetryUpload(MemoryDraft draft) {
                viewModel.retryDraft(draft, creatorName).observe(getViewLifecycleOwner(), res -> {
                    if (res.status == Result.Status.SUCCESS) {
                        Toast.makeText(requireContext(), "Draft uploaded!", Toast.LENGTH_SHORT).show();
                        refreshDrafts();
                        loadTab(currentTab);
                    } else if (res.status == Result.Status.ERROR) {
                        Toast.makeText(requireContext(), res.message, Toast.LENGTH_SHORT).show();
                        refreshDrafts();
                    }
                });
            }

            @Override
            public void onDeleteDraft(MemoryDraft draft) {
                viewModel.deleteDraft(draft.getLocalId(), () -> {
                    if (isAdded()) requireActivity().runOnUiThread(ArchiveFragment.this::refreshDrafts);
                });
            }
        });
        binding.rvDrafts.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvDrafts.setAdapter(draftAdapter);

        binding.tabLayoutArchive.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(TabLayout.Tab tab) {
                currentTab = tab.getPosition();
                loadTab(currentTab);
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) { loadTab(tab.getPosition()); }
        });

        loadTab(0);
        refreshDrafts();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadTab(currentTab);
        refreshDrafts();
    }

    private void loadTab(int position) {
        LiveData<Result<List<Memory>>> source;
        if (position == 0) source = viewModel.loadCreated();
        else if (position == 1) source = viewModel.loadSaved();
        else source = viewModel.loadUnlocked();

        source.observe(getViewLifecycleOwner(), res -> {
            binding.progressArchive.setVisibility(res.status == Result.Status.LOADING ? View.VISIBLE : View.GONE);
            if (res.status == Result.Status.SUCCESS) {
                boolean empty = res.data == null || res.data.isEmpty();
                binding.tvArchiveEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
                memoryAdapter.submitList(res.data);
            } else if (res.status == Result.Status.ERROR) {
                Toast.makeText(requireContext(), res.message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void refreshDrafts() {
        viewModel.loadDrafts().observe(getViewLifecycleOwner(), drafts -> {
            boolean hasDrafts = drafts != null && !drafts.isEmpty();
            binding.layoutDraftsSection.setVisibility(hasDrafts ? View.VISIBLE : View.GONE);
            draftAdapter.submitList(drafts);
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
