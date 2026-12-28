package com.wagle.wagleserver.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/** 부스가 신청한 자리. 신청된 자리만 저장한다. 한 자리는 한 부스만, 한 부스는 한 자리만 쓸 수 있다 */
@Entity
@Table(name = "booth_seat", uniqueConstraints = {
        @UniqueConstraint(name = "uk_booth_seat_festival_seat", columnNames = {"festival_id", "seat"}),
        @UniqueConstraint(name = "uk_booth_seat_booth", columnNames = "booth_id")
})
@Getter
@Setter
public class BoothSeat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "booth_seat_id")
    private Long id;

    @Column(name = "festival_id", nullable = false)
    private Long festivalId;

    @Column(name = "booth_id", nullable = false)
    private Long boothId;

    // 자리 이름 (A1~D6)
    @Column(nullable = false, length = 2)
    private String seat;
}
