package cz.cvut.fel.ear.sis.model;

import jakarta.persistence.*;

@Entity
@NamedQuery(name = "Room.countByBuilding", query = "SELECT COUNT(r) FROM Room r WHERE r.building.id = :buildingId")
public class Room {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE)
    private Long id;

    @Column(nullable = false, unique = true)
    private String name;

    @ManyToOne(optional = false)
    private Building building;

    @Column(nullable = false)
    private int capacity;

    protected Room() {
    }

    public Room(String name, Building building, int capacity) {
        this.name = name;
        this.building = building;
        this.capacity = capacity;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Building getBuilding() {
        return building;
    }

    public void setBuilding(Building building) {
        this.building = building;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }
}
