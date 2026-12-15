package com.example.project;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.List;

public class CourseAdapter extends RecyclerView.Adapter<CourseAdapter.CourseViewHolder> {
    private List<Course> courseList;

    public CourseAdapter(List<Course> courseList) {
        this.courseList = courseList;
    }

    @NonNull
    @Override
    public CourseViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_course, parent, false);
        return new CourseViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CourseViewHolder holder, int position) {
        Course course = courseList.get(position);
        holder.tvCode.setText(course.getCode());
        holder.tvName.setText(course.getName());
        holder.tvInstructor.setText("Instructor: " + course.getInstructor());
        holder.tvSchedule.setText("Schedule: " + course.getSchedule());
        holder.tvDesc.setText(course.getDescription());

        holder.btnEnroll.setOnClickListener(v -> {
            holder.btnEnroll.setText("Enrolled ✓");
            holder.btnEnroll.setEnabled(false);

            FirebaseAuth auth = FirebaseAuth.getInstance();
            if (auth.getCurrentUser() != null) {
                FirebaseFirestore db = FirebaseFirestore.getInstance();
                db.collection("users").document(auth.getCurrentUser().getUid())
                        .collection("enrolled_courses").document(course.getId()).set(course);
            }
            Toast.makeText(v.getContext(), "Successfully Enrolled in " + course.getName(), Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    public int getItemCount() {
        return courseList.size();
    }

    static class CourseViewHolder extends RecyclerView.ViewHolder {
        TextView tvCode, tvName, tvInstructor, tvSchedule, tvDesc;
        Button btnEnroll;

        public CourseViewHolder(@NonNull View itemView) {
            super(itemView);
            tvCode = itemView.findViewById(R.id.tvCourseCode);
            tvName = itemView.findViewById(R.id.tvCourseName);
            tvInstructor = itemView.findViewById(R.id.tvCourseInstructor);
            tvSchedule = itemView.findViewById(R.id.tvCourseSchedule);
            tvDesc = itemView.findViewById(R.id.tvCourseDesc);
            btnEnroll = itemView.findViewById(R.id.btnEnrollCourse);
        }
    }
}
