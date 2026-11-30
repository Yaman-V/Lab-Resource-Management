package com.lab.resources;

public class ComputerWorkstationResourceFactory extends ResourceFactory {
    @Override
    public ComputerWorkstation createResource() {
        return new ComputerWorkstation();
    }
}
