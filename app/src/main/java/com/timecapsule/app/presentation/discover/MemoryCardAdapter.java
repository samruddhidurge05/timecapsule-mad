package com.timecapsule.app.presentation.discover;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.timecapsule.app.R;
import com.timecapsule.app.databinding.ItemMemoryCardBinding;
import com.timecapsule.app.di.ServiceLocator;
import com.timecapsule.app.domain.model.Memory;
import com.timecapsule.app.utils.GeoUtils;
import java.util.ArrayList;
import java.util.List;

public class MemoryCardAdapter extends RecyclerView.Adapter<MemoryCardAdapter.MemoryViewHolder> {

    public interface OnMemoryClickListener {
        void onMemoryClick(Memory memory);
    }

    private final List<Memory> items = new ArrayList<>();
    private final OnMemoryClickListener listener;

    public MemoryCardAdapter(OnMemoryClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<Memory> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public MemoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemMemoryCardBinding binding = ItemMemoryCardBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new MemoryViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull MemoryViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    class MemoryViewHolder extends RecyclerView.ViewHolder {
        private final ItemMemoryCardBinding binding;

        MemoryViewHolder(ItemMemoryCardBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Memory memory) {
            binding.tvCardTitle.setText(memory.getTitle());
            binding.tvCardCategory.setText(memory.getCategory());
            binding.tvCardPlace.setText(memory.getLocationName());
            binding.tvCardDistance.setText(GeoUtils.formatDistance(memory.getDistanceMeters()));

            String creator = memory.getCreatorDisplayName();
            binding.tvCardCreator.setText(
                    (creator != null && !creator.isEmpty()) ? "By " + creator : "Anonymous Explorer"
            );

            if (memory.isUnlocked()) {
                binding.tvCardLockBadge.setText("Unlocked");
                binding.tvCardLockBadge.setBackgroundResource(R.drawable.bg_badge_unlocked);
                binding.tvCardLockBadge.setTextColor(
                        ContextCompat.getColor(binding.getRoot().getContext(), R.color.tc_deep_forest_green));
            } else {
                String label = memory.isQrUnlock() ? "Sealed (QR)" : "Sealed (GPS)";
                binding.tvCardLockBadge.setText(label);
                binding.tvCardLockBadge.setBackgroundResource(R.drawable.bg_badge_locked);
                binding.tvCardLockBadge.setTextColor(
                        ContextCompat.getColor(binding.getRoot().getContext(), R.color.tc_muted_terracotta));
            }

            if (memory.getCoverImagePath() != null && !memory.getCoverImagePath().isEmpty() && memory.isUnlocked()) {
                binding.ivMemoryCover.setVisibility(View.VISIBLE);
                ServiceLocator.getInstance().getMemoryRepository()
                        .getStorageReference(memory.getCoverImagePath())
                        .getDownloadUrl()
                        .addOnSuccessListener(uri -> Glide.with(binding.ivMemoryCover).load(uri).into(binding.ivMemoryCover))
                        .addOnFailureListener(e -> binding.ivMemoryCover.setVisibility(View.GONE));
            } else {
                binding.ivMemoryCover.setVisibility(View.GONE);
            }

            binding.getRoot().setOnClickListener(v -> listener.onMemoryClick(memory));
        }
    }
}
