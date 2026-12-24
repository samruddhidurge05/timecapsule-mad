package com.timecapsule.app.presentation.archive;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.timecapsule.app.databinding.ActivityTrailDetailBinding;
import com.timecapsule.app.di.ServiceLocator;
import com.timecapsule.app.domain.model.Result;
import com.timecapsule.app.presentation.discover.MemoryCardAdapter;
import com.timecapsule.app.presentation.memory.MemoryDetailActivity;
import java.util.List;

public class TrailDetailActivity extends AppCompatActivity {
    public static final String EXTRA_TRAIL_TITLE = "extra_trail_title";
    public static final String EXTRA_TRAIL_DESC = "extra_trail_desc";
    public static final String EXTRA_MEMORY_IDS = "extra_memory_ids";

    private ActivityTrailDetailBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityTrailDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnBackTrail.setOnClickListener(v -> finish());
        binding.tvTrailDetailTitle.setText(getIntent().getStringExtra(EXTRA_TRAIL_TITLE));
        binding.tvTrailDetailDesc.setText(getIntent().getStringExtra(EXTRA_TRAIL_DESC));

        MemoryCardAdapter adapter = new MemoryCardAdapter(memory -> {
            Intent intent = new Intent(this, MemoryDetailActivity.class);
            intent.putExtra(MemoryDetailActivity.EXTRA_MEMORY_ID, memory.getMemoryId());
            startActivity(intent);
        });
        binding.rvTrailMemories.setLayoutManager(new LinearLayoutManager(this));
        binding.rvTrailMemories.setAdapter(adapter);

        List<String> memoryIds = getIntent().getStringArrayListExtra(EXTRA_MEMORY_IDS);
        ServiceLocator.getInstance().getMemoryRepository().fetchMemoriesByIds(memoryIds).observe(this, res -> {
            binding.progressTrail.setVisibility(res.status == Result.Status.LOADING ? View.VISIBLE : View.GONE);
            if (res.status == Result.Status.SUCCESS) {
                adapter.submitList(res.data);
            } else if (res.status == Result.Status.ERROR) {
                Toast.makeText(this, res.message, Toast.LENGTH_SHORT).show();
            }
        });
    }
}
