package com.example.project;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class ExamAdapter extends RecyclerView.Adapter<ExamAdapter.ViewHolder> {
    public interface OnExamClickListener {
        void onExamClick(Exam exam);
    }

    private List<Exam> list;
    private OnExamClickListener listener;

    public ExamAdapter(List<Exam> list) {
        this.list = list;
    }

    public ExamAdapter(List<Exam> list, OnExamClickListener listener) {
        this.list = list;
        this.listener = listener;
    }

    public void setOnExamClickListener(OnExamClickListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_exam, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Exam item = list.get(position);
        holder.tvTitle.setText(item.getExamTitle());
        holder.tvCourse.setText(item.getCourseName());
        holder.tvDate.setText("Date: " + item.getDate());
        holder.tvTime.setText("Time: " + item.getTime());
        holder.tvLocation.setText("Location: " + item.getLocation());

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onExamClick(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvCourse, tvDate, tvTime, tvLocation;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvExamTitle);
            tvCourse = itemView.findViewById(R.id.tvExamCourse);
            tvDate = itemView.findViewById(R.id.tvExamDate);
            tvTime = itemView.findViewById(R.id.tvExamTime);
            tvLocation = itemView.findViewById(R.id.tvExamLocation);
        }
    }
}
