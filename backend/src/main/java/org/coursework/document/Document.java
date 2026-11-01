package org.coursework.document;

import jakarta.persistence.*;
import org.coursework.user.User;

import java.time.Instant;

import static jakarta.persistence.EnumType.STRING;
import static jakarta.persistence.FetchType.LAZY;
import static jakarta.persistence.GenerationType.SEQUENCE;

@Entity
@Table(name = "documents", indexes = @Index(columnList = "sha256"))
public class Document {
    @Id
    @GeneratedValue(strategy = SEQUENCE) private long id;
    @ManyToOne(fetch = LAZY, optional = false) private User owner;
    @Column(nullable = false) private String originalFilename;
    @Enumerated(STRING) @Column(nullable = false) private DocumentFormat format;
    @Column(nullable = false) private long sizeBytes;
    @Column(nullable = false, length = 64) private String sha256;
    @Column(nullable = false, unique = true) private String storageKey;
    @Enumerated(STRING) @Column(nullable = false) private DocumentStatus status;
    @Column(nullable = false) private Instant uploadedAt;
    private String docType;
    @Column(columnDefinition = "text") private String summary;
}
