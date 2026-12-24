package com.timecapsule.app.presentation.discover;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.timecapsule.app.databinding.ItemTrailCardBinding;
import com.timecapsule.app.domain.model.MemoryTrail;
import java.util.ArrayList;
import java.util.List;

public class TrailCardAdapter extends RecyclerView.Adapter<TrailCardAdapter.TrailViewHolder> {

    public interface OnTrailClickListener {
        void onTrailClick(MemoryTrail trail);
    }

    private final List<MemoryTrail> items = new ArrayList<>();
    private final OnTrailClickListener listener;

    public TrailCardAdapter(OnTrailClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<MemoryTrail> newItems) {
        items.clear();
        if (newItems != null) items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public TrailViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemTrailCardBinding binding = ItemTrailCardBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new TrailViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull TrailViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    class TrailViewHolder extends RecyclerView.ViewHolder {
        private final ItemTrailCardBinding binding;

        TrailViewHolder(ItemTrailCardBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(MemoryTrail trail) {
            binding.tvTrailTitle.setText(trail.getTitle());
            binding.tvTrailDesc.setText(trail.getDescription());
            int count = trail.getMemoryIds() != null ? trail.getMemoryIds().size() : 0;
            binding.tvTrailCount.setText(count + " stops");
            binding.getRoot().setOnClickListener(v -> listener.onTrailClick(trail));
        }
    }
}
