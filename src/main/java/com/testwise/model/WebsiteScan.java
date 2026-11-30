package com.testwise.model;
import jakarta.persistence.*;
@Entity
public class WebsiteScan {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Column(length=4096) public String url;
 @Column(length=4096) public String title;
 public String status;
 public java.time.Instant scannedAt;
 public long loadTimeMs;
 public int findingCount;
 @Lob @Column(columnDefinition="LONGTEXT") public String report;
}
