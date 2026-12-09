package com.medicare.Models.Clinical;

import java.io.Serializable;

public class MedicalFile implements Serializable {
    private static final long serialVersionUID = 1L;

    // Patient [ref -> ID, owned by Patient]
    // allergies
    // chronic conditions / medical history?
    // List<Consultation> [aggregates -> IDs]
}
