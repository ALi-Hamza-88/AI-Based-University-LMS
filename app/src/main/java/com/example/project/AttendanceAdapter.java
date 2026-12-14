package com.example.project;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class AttendanceAdapter extends RecyclerView.Adapter<AttendanceAdapter.ViewHolder> {
    private List<AttendanceRecord> list;

    public AttendanceAdapter(List<AttendanceRecord> list) {
        this.list = list;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_attendance, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        AttendanceRecord item = list.get(position);
        int percentage = item.getPercentage();
        holder.tvCourse.setText(item.getCourseName());
        holder.tvPercentage.setText(percentage + "%");
        holder.tvDetails.setText("Attended: " + item.getClassesAttended() + " / Total: " + item.getTotalClasses() + " classes");
        holder.progressBar.setProgress(percentage);
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvCourse, tvPercentage, tvDetails;
        ProgressBar progressBar;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvCourse = itemView.findViewById(R.id.tvAttendanceCourse);
            tvPercentage = itemView.findViewById(R.id.tvAttendancePercentage);
            tvDetails = itemView.findViewById(R.id.tvAttendanceDetails);
            progressBar = itemView.findViewById(R.id.progressBarAttendance);
        }
    }
}
