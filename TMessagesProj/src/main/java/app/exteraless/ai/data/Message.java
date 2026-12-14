package app.exteraless.ai.data;

import java.util.Arrays;
import java.util.Objects;

public final class Message {

    private final String role;
    private final String content;
    private byte[] imageData;
    private String mimeType;

    public Message(String role, String content) {
        this.role = role;
        this.content = content;
    }

    public Message(String role, String content, byte[] imageData, String mimeType) {
        this.role = role;
        this.content = content;
        this.imageData = imageData;
        this.mimeType = mimeType;
    }

    public String role() {
        return role;
    }

    public String content() {
        return content;
    }

    public byte[] getImageData() {
        return imageData;
    }

    public String getMimeType() {
        return mimeType;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (other == null || Message.class != other.getClass()) {
            return false;
        }
        Message message = (Message) other;
        return Objects.equals(role, message.role)
                && Objects.equals(content, message.content)
                && Arrays.equals(imageData, message.imageData)
                && Objects.equals(mimeType, message.mimeType);
    }

    @Override
    public int hashCode() {
        int result = Objects.hash(role, content, mimeType);
        return 31 * result + Arrays.hashCode(imageData);
    }
}
