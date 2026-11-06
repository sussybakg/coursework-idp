package org.coursework.document.entity;

import jakarta.persistence.*;
import lombok.Getter;
import org.coursework.document.enums.DocumentFormat;
import org.coursework.document.enums.DocumentStatus;
import org.coursework.document.enums.DocumentType;
import org.coursework.user.entity.User;
import org.hibernate.annotations.Type;

import javax.print.Doc;
import java.time.Instant;

import static jakarta.persistence.EnumType.STRING;
import static jakarta.persistence.FetchType.LAZY;
import static jakarta.persistence.GenerationType.SEQUENCE;

@Getter
@Entity
@Table(name = "documents", indexes = @Index(columnList = "sha256"))
public class Document {
    @Id
    @GeneratedValue(strategy = SEQUENCE)
    private long id;
    @ManyToOne(fetch = LAZY, optional = false)
    private User owner;
    @Column(nullable = false)
    private String originalFilename;
    @Enumerated(STRING)
    @Column(nullable = false)
    private DocumentFormat format;
    @Column(nullable = false)
    private long sizeBytes;
    @Column(nullable = false, length = 64)
    private String sha256;
    @Column(nullable = false, unique = true)
    private String storageKey;
    @Enumerated(STRING)
    @Column(nullable = false)
    private DocumentStatus status;
    @Column(nullable = false)
    private Instant uploadedAt;
    @Column(columnDefinition = "text")
    private String documentText;
    private DocumentType docType;
    @Column(columnDefinition = "text")
    private String summary;

    public Document() {}

    public Document(User owner,
                    String originalFilename,
                    DocumentFormat format,
                    long sizeBytes,
                    String sha256,
                    String storageKey,
                    DocumentStatus status,
                    Instant uploadedAt,
                    String documentText,
                    DocumentType docType,
                    String summary) {
        this.docType = docType;
        this.format = format;
        this.originalFilename = originalFilename;
        this.owner = owner;
        this.sha256 = sha256;
        this.sizeBytes = sizeBytes;
        this.status = status;
        this.storageKey = storageKey;
        this.summary = summary;
        this.uploadedAt = uploadedAt;
        this.documentText = documentText;
    }
}
