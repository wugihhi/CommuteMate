package project.group1.commutemate.account;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

/** Avatar bytes live outside the users table so normal account lookups stay lightweight. */
@Entity
@Table(name = "user_avatars")
public class UserAvatar {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Lob
    @Column(name = "image_data", nullable = false)
    private byte[] data;

    @Column(name = "content_type", nullable = false, length = 40)
    private String contentType;

    protected UserAvatar() {
    }

    public UserAvatar(Long userId, byte[] data, String contentType) {
        this.userId = userId;
        this.data = data;
        this.contentType = contentType;
    }

    public Long getUserId() { return userId; }
    public byte[] getData() { return data; }
    public String getContentType() { return contentType; }
}
