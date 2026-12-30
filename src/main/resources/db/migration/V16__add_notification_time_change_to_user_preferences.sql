alter table user_preferences
    add column previous_notification_time time,
    add column notification_time_changed_on date;
