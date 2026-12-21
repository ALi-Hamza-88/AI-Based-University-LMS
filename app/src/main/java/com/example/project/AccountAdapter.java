package com.example.project;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class AccountAdapter extends RecyclerView.Adapter<AccountAdapter.ViewHolder> {
    public interface OnAccountRemoveListener {
        void onRemoveAccount(StudentProfile profile);
    }

    public interface OnAccountEditListener {
        void onEditAccount(StudentProfile profile);
    }

    private List<StudentProfile> list;
    private OnAccountRemoveListener removeListener;
    private OnAccountEditListener editListener;

    public AccountAdapter(List<StudentProfile> list) {
        this.list = list;
    }

    public AccountAdapter(List<StudentProfile> list, OnAccountRemoveListener removeListener) {
        this.list = list;
        this.removeListener = removeListener;
    }

    public AccountAdapter(List<StudentProfile> list, OnAccountRemoveListener removeListener, OnAccountEditListener editListener) {
        this.list = list;
        this.removeListener = removeListener;
        this.editListener = editListener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_account, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        StudentProfile profile = list.get(position);
        holder.tvName.setText(profile.getName());
        holder.tvEmail.setText(profile.getEmail());
        holder.tvMeta.setText("ID: " + profile.getStudentId() + " | " + profile.getDepartment());

        String role = profile.getRole() != null ? profile.getRole() : "Student";
        holder.tvRole.setText(role.toUpperCase());

        if ("Teacher".equalsIgnoreCase(role)) {
            holder.tvRole.setBackgroundColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.role_teacher));
        } else if ("Admin/HoD".equalsIgnoreCase(role) || "Admin".equalsIgnoreCase(role)) {
            holder.tvRole.setBackgroundColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.role_admin));
        } else {
            holder.tvRole.setBackgroundColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.role_student));
        }

        holder.btnEdit.setOnClickListener(v -> {
            if (editListener != null) {
                editListener.onEditAccount(profile);
            }
        });

        holder.btnRemove.setOnClickListener(v -> {
            if (removeListener != null) {
                removeListener.onRemoveAccount(profile);
            }
        });
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvEmail, tvMeta, tvRole;
        Button btnEdit, btnRemove;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvAccountName);
            tvEmail = itemView.findViewById(R.id.tvAccountEmail);
            tvMeta = itemView.findViewById(R.id.tvAccountMeta);
            tvRole = itemView.findViewById(R.id.tvAccountRole);
            btnEdit = itemView.findViewById(R.id.btnEditAccount);
            btnRemove = itemView.findViewById(R.id.btnRemoveAccount);
        }
    }
}
