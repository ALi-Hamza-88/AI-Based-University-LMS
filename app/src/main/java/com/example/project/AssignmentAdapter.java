package com.example.project;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class AssignmentAdapter extends RecyclerView.Adapter<AssignmentAdapter.ViewHolder> {
    private List<Assignment> list;
    private OnItemClickListener listener;

    public interface OnItemClickListener {
        void onItemClick(Assignment assignment);
    }

    public AssignmentAdapter(List<Assignment> list, OnItemClickListener listener) {
        this.list = list;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_assignment, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Assignment item = list.get(position);
        holder.tvTitle.setText(item.getTitle());
        holder.tvDeadline.setText("Deadline: " + item.getDeadline());
        holder.tvStatus.setText(item.getStatus());
        holder.tvDesc.setText(item.getDescription());

        if ("Submitted".equalsIgnoreCase(item.getStatus()) || "Graded".equalsIgnoreCase(item.getStatus())) {
            holder.tvStatus.setTextColor(holder.itemView.getResources().getColor(android.R.color.holo_green_dark));
        } else {
            holder.tvStatus.setTextColor(holder.itemView.getResources().getColor(android.R.color.holo_orange_dark));
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onItemClick(item);
        });
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvDeadline, tvStatus, tvDesc;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvAssignmentTitle);
            tvDeadline = itemView.findViewById(R.id.tvAssignmentDeadline);
            tvStatus = itemView.findViewById(R.id.tvAssignmentStatus);
            tvDesc = itemView.findViewById(R.id.tvAssignmentDesc);
        }
    }
}
