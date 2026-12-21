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
    public interface OnCourseClickListener {
        void onCourseClick(Course course);
    }

    private List<Course> courseList;
    private String userRole = "Student";
    private OnCourseClickListener listener;

    public CourseAdapter(List<Course> courseList, String userRole) {
        this.courseList = courseList;
        this.userRole = userRole != null ? userRole : "Student";
    }

    public CourseAdapter(List<Course> courseList, String userRole, OnCourseClickListener listener) {
        this.courseList = courseList;
        this.userRole = userRole != null ? userRole : "Student";
        this.listener = listener;
    }

    public void setUserRole(String userRole) {
        this.userRole = userRole != null ? userRole : "Student";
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

        // Students see Enroll button; Admins and Teachers manage/view courses without Enroll button
        if ("Student".equalsIgnoreCase(userRole)) {
            holder.btnEnroll.setVisibility(View.VISIBLE);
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
        } else {
            holder.btnEnroll.setVisibility(View.GONE);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onCourseClick(course);
            }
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
