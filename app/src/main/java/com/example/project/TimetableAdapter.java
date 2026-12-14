package com.example.project;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class TimetableAdapter extends RecyclerView.Adapter<TimetableAdapter.ViewHolder> {
    private List<TimetableEntry> list;

    public TimetableAdapter(List<TimetableEntry> list) {
        this.list = list;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_timetable, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        TimetableEntry item = list.get(position);
        holder.tvDayPeriod.setText(item.getDay().toUpperCase() + " - " + item.getPeriod() + " (" + item.getTime() + ")");
        holder.tvSection.setText(item.getSection());
        holder.tvTime.setText("Time: " + item.getTime());
        holder.tvCourse.setText(item.getCourseName());
        holder.tvRoomInstructor.setText("Room: " + item.getRoom() + " | Instructor: " + item.getInstructor());
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvDayPeriod, tvSection, tvTime, tvCourse, tvRoomInstructor;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDayPeriod = itemView.findViewById(R.id.tvDayPeriod);
            tvSection = itemView.findViewById(R.id.tvSection);
            tvTime = itemView.findViewById(R.id.tvTime);
            tvCourse = itemView.findViewById(R.id.tvCourse);
            tvRoomInstructor = itemView.findViewById(R.id.tvRoomInstructor);
        }
    }
}
