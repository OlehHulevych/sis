package cz.cvut.fel.ear.sis.dao;

import cz.cvut.fel.ear.sis.model.Building;
import org.springframework.stereotype.Repository;

@Repository
public class BuildingDao extends BaseDao<Building> {

    public BuildingDao() {
        super(Building.class);
    }
}
