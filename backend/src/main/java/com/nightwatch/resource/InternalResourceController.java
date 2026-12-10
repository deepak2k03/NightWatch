package com.nightwatch.resource;

import com.nightwatch.resource.dto.ResourceView;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/v1/resources")
public class InternalResourceController {

    private final ResourceService resourceService;

    public InternalResourceController(ResourceService resourceService) {
        this.resourceService = resourceService;
    }

    @GetMapping("/{resourceId}")
    public ResourceView getResourceForAgent(@PathVariable String resourceId) {
        return resourceService.getResource(resourceId);
    }
}
