package com.lab.resources;

public class LaboratoryResourceFactory extends ResourceFactory {
    @Override
    public Laboratory createResource() {
        return new Laboratory();
    }
}
