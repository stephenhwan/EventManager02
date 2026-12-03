package com.example.eventmanager;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Shows a list of events (main screen and advanced-search results). */
public class EventAdapter extends RecyclerView.Adapter<EventAdapter.VH> {

    public interface OnEventClickListener {
        void onEventClick(Event event);
    }

    private List<Event> items = new ArrayList<>();
    private Map<Long, Integer> sessionCounts = new HashMap<>(); // eventId -> number of sessions
    private final OnEventClickListener listener;

    public EventAdapter(OnEventClickListener listener) {
        this.listener = listener;
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView tvName;
        final TextView tvDate;
        final TextView tvLocation;
        final TextView tvOrganiser;
        final TextView tvSessions;
        final TextView tvType;
        final TextView tvStatus;

        VH(View v) {
            super(v);
            tvName = v.findViewById(R.id.tvEventName);
            tvDate = v.findViewById(R.id.tvEventDate);
            tvLocation = v.findViewById(R.id.tvEventLocation);
            tvOrganiser = v.findViewById(R.id.tvEventOrganiser);
            tvSessions = v.findViewById(R.id.tvEventSessions);
            tvType = v.findViewById(R.id.tvEventType);
            tvStatus = v.findViewById(R.id.tvEventStatus);
        }
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_event, parent, false);
        return new VH(v);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        Event e = items.get(position);
        holder.tvName.setText(e.getName());
        holder.tvDate.setText("📅  " + e.getDate());
        holder.tvLocation.setText("📍  " + e.getLocation());
        holder.tvOrganiser.setText("👤  " + e.getOrganiser());

        Integer count = sessionCounts.get(e.getId());
        holder.tvSessions.setText(holder.itemView.getContext().getString(
                R.string.sessions_count, count == null ? 0 : count));

        holder.tvType.setText(e.getType());
        holder.tvStatus.setText(e.getStatus());
        int colorRes;
        switch (e.getStatus()) {
            case "Upcoming":
                colorRes = R.color.status_upcoming;
                break;
            case "Completed":
                colorRes = R.color.status_completed;
                break;
            default:
                colorRes = R.color.status_cancelled;
                break;
        }
        holder.tvStatus.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), colorRes));
        holder.itemView.setOnClickListener(v -> listener.onEventClick(e));
    }

    public void submit(List<Event> list, Map<Long, Integer> counts) {
        items = list;
        sessionCounts = counts;
        notifyDataSetChanged();
    }
}
