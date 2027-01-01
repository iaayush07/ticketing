package com.onerivet.ticketing.catalog.model;

import com.onerivet.ticketing.auth.model.User;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(name = "theatres")
@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Theatre {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="partner_id")
    private User partner;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="city_id")
    private City city;
    private String name;
    private String address;
    @Enumerated(EnumType.STRING)
    private TheatreStatus status;
    @CreationTimestamp
    private Instant createdAt;

    public void changeStatus(TheatreStatus status){
        this.status = status;
    }
}
