package com.dobby.domain.defect.entity;

import com.dobby.domain.file.entity.StoredFile;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "defect_photos")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DefectPhoto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "defect_photo_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "defect_id", nullable = false)
    private Defect defect;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "file_id", nullable = false)
    private StoredFile file;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    DefectPhoto(Defect defect, StoredFile file, int sortOrder) {
        this.defect = defect;
        this.file = file;
        this.sortOrder = sortOrder;
    }
}
