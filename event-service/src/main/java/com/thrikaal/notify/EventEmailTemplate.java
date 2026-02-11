package com.thrikaal.notify;


import com.thrikaal.entity.Event;

public class EventEmailTemplate {

    public static String buildEventMail(Event event) {

        return """
            <html>
              <body>
                <h2>📢 New Event Announcement</h2>
                <p><b>Title:</b> %s</p>
                <p><b>Description:</b> %s</p>
                <p><b>Category:</b> %s</p>
                <p><b>Priority:</b> %s</p>
                <p><b>Status:</b> %s</p>
                <p><b>Starts:</b> %s %s</p>
                <p><b>Ends:</b> %s %s</p>
                <p><b>Meeting Type:</b> %s</p>
                <p><b>Meeting Link / Location:</b> %s</p>
                <br/>
                <p>Regards,<br/><b>HR Team</b></p>
              </body>
            </html>
        """.formatted(
                event.getTitle(),
                event.getDescription(),
                event.getCategory(),
                event.getPriority(),
                event.getStatus(),
                event.getStartDate(),
                event.getStartTime(),
                event.getEndDate(),
                event.getEndTime(),
                event.getMeetingType(),
                event.getMeetingLink()
        );
    }


    public static String buildEventCancelledMail(Event event) {
        return """
        <html>
          <body>
            <h2>❌ Event Cancelled</h2>
            <p>The following event has been cancelled:</p>
            <p><b>Title:</b> %s</p>
            <p><b>Date:</b> %s</p>
            <p><b>Time:</b> %s - %s</p>
            <p>We regret the inconvenience.</p>
            <br/>
            <p>Regards,<br/><b>HR Team</b></p>
          </body>
        </html>
        """.formatted(
                event.getTitle(),
                event.getStartDate(),
                event.getStartTime(),
                event.getEndTime()
        );
    }


}
