package com.example.eventmanager;

/** Model of one event (immutable: all fields are final). */
public class Event {
    private final long id;
    private final String name;
    private final String date;          // dd/MM/yyyy
    private final String location;
    private final String organiser;
    private final String type;
    private final String status;
    private final String description;   // optional
    private final String contactEmail;  // optional
    private final String contactPhone;  // optional

    public Event(long id, String name, String date, String location, String organiser,
                 String type, String status, String description,
                 String contactEmail, String contactPhone) {
        this.id = id;
        this.name = name;
        this.date = date;
        this.location = location;
        this.organiser = organiser;
        this.type = type;
        this.status = status;
        this.description = description;
        this.contactEmail = contactEmail;
        this.contactPhone = contactPhone;
    }

    public long getId() { return id; }
    public String getName() { return name; }
    public String getDate() { return date; }
    public String getLocation() { return location; }
    public String getOrganiser() { return organiser; }
    public String getType() { return type; }
    public String getStatus() { return status; }
    public String getDescription() { return description; }
    public String getContactEmail() { return contactEmail; }
    public String getContactPhone() { return contactPhone; }
}
