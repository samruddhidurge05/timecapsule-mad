package com.timecapsule.app.presentation.archive;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.timecapsule.app.databinding.ItemDraftCardBinding;
import com.timecapsule.app.domain.model.MemoryDraft;
import java.util.ArrayList;
import java.util.List;

public class DraftAdapter extends RecyclerView.Adapter<DraftAdapter.DraftViewHolder> {

    public interface OnDraftActionListener {
        void onRetryUpload(MemoryDraft draft);
        void onDeleteDraft(MemoryDraft draft);
    }

    private final List<MemoryDraft> items = new ArrayList<>();
    private final OnDraftActionListener listener;

    public DraftAdapter(OnDraftActionListener listener) {
        this.listener = listener;
    }

    public void submitList(List<MemoryDraft> drafts) {
        items.clear();
        if (drafts != null) items.addAll(drafts);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public DraftViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemDraftCardBinding binding = ItemDraftCardBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new DraftViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull DraftViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    class DraftViewHolder extends RecyclerView.ViewHolder {
        private final ItemDraftCardBinding binding;

        DraftViewHolder(ItemDraftCardBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(MemoryDraft draft) {
            binding.tvDraftTitle.setText(draft.getTitle());
            String statusText = "Status: " + draft.getUploadStatus();
            if (draft.getErrorMessage() != null && !draft.getErrorMessage().isEmpty()) {
                statusText += " — " + draft.getErrorMessage();
            }
            binding.tvDraftStatus.setText(statusText);
            binding.btnRetryDraft.setOnClickListener(v -> listener.onRetryUpload(draft));
            binding.btnDeleteDraft.setOnClickListener(v -> listener.onDeleteDraft(draft));
        }
    }
}
