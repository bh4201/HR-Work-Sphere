# WebSocket Chat Feature Implementation

## Overview
This implementation adds real-time WebSocket-based chat functionality to the HR Management Portal, replacing the static dummy data with live, interactive messaging.

## Files Created/Modified

### Backend Files:
1. **`src/main/java/com/hr/config/WebSocketConfig.java`** - WebSocket configuration
2. **`src/main/java/com/hr/entity/Message.java`** - Message entity for database storage
3. **`src/main/java/com/hr/repository/MessageRepo.java`** - Repository for message operations
4. **`src/main/java/com/hr/controller/ChatController.java`** - WebSocket message handling
5. **`src/main/java/com/hr/service/ChatService.java`** - Chat business logic
6. **`pom.xml`** - Added WebSocket dependency

### Frontend Files:
1. **`src/main/resources/static/js/chat.js`** - WebSocket client implementation
2. **`src/main/resources/templates/user-base.html`** - Updated user dashboard with live chat
3. **`src/main/resources/templates/base.html`** - Updated admin dashboard with live chat

## Database Setup

The application will automatically create the `messages` table when you run it. The table structure:

```sql
CREATE TABLE messages (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sender_id BIGINT,
    sender_name VARCHAR(255),
    receiver_id BIGINT,
    receiver_name VARCHAR(255),
    content TEXT,
    timestamp DATETIME,
    message_type VARCHAR(20)
);
```

## Features Implemented

### 1. Real-time Messaging
- Users can send and receive messages instantly
- Messages are broadcast to all connected users
- Join/leave notifications when users connect/disconnect

### 2. Message Persistence
- All messages are stored in the database
- Message history is maintained
- Support for different message types (CHAT, JOIN, LEAVE)

### 3. User Integration
- Uses existing session data (name, designation)
- Messages show sender information
- Different styling for sent vs received messages

### 4. Cross-Platform Support
- Works on both admin and user dashboards
- Responsive design for mobile and desktop

## How to Test

### Step 1: Start the Application
```bash
# Navigate to the project directory
cd HR-Management-Portal

# Run the application
mvn spring-boot:run
```

### Step 2: Open Multiple Browser Windows/Tabs
1. Open your browser and go to `http://localhost:8080`
2. Login as different users in separate browser windows/incognito tabs
3. Navigate to either user or admin dashboard

### Step 3: Test Chat Functionality
1. Click the chat icon (chat.gif) in the bottom-right corner
2. The chat panel will slide out from the right
3. Type a message and press Enter or click Send
4. You should see the message appear in all connected chat windows
5. Open another browser window/tab with a different user and repeat

### Step 4: Verify Features
- **Real-time messaging**: Messages appear instantly in all windows
- **Join notifications**: When a user opens chat, others see "[User] joined the chat"
- **Message persistence**: Refresh the page and reconnect - messages should persist
- **User identification**: Messages show who sent them
- **Responsive design**: Test on mobile devices

## WebSocket Endpoints

- **Connection**: `/ws` (with SockJS fallback)
- **Send Message**: `/app/chat.send`
- **New User**: `/app/chat.newUser`
- **Subscribe**: `/topic/public`

## Troubleshooting

### Issue: Chat doesn't connect
- Check browser console for WebSocket errors
- Ensure the application is running on the correct port
- Try refreshing the page

### Issue: Messages not showing
- Check if WebSocket connection is established
- Verify session data is available (user must be logged in)
- Check browser developer tools Network tab for WebSocket frames

### Issue: Database errors
- Ensure MySQL is running
- Check database connection in `application.properties`
- Verify the `messages` table is created

## Technical Details

### WebSocket Flow:
1. User clicks chat icon → JavaScript connects to WebSocket
2. Connection established → User joins the chat room
3. User types message → Message sent to server via WebSocket
4. Server broadcasts message → All connected clients receive it
5. Message displayed in chat UI → Message saved to database

### Security Considerations:
- Messages are not encrypted in this basic implementation
- Consider adding user authentication for WebSocket connections
- Implement message validation and sanitization for production use

## Next Steps for Enhancement

1. **Private Messaging**: Implement one-to-one chat between specific users
2. **Message History**: Load previous messages when chat opens
3. **File Sharing**: Add support for sending files/images
4. **Typing Indicators**: Show when someone is typing
5. **Message Status**: Read receipts and delivery confirmations
6. **Chat Rooms**: Create department-specific chat rooms

## Dependencies Added

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-websocket</artifactId>
</dependency>
```

The chat feature is now fully functional and ready for testing!
