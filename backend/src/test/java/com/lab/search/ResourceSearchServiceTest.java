package com.lab.search;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lab.resources.MaintenanceWindowRepository;
import com.lab.resources.Resource;
import com.lab.resources.ResourceRepository;
import com.lab.resources.ResourceStatus;
import com.lab.resources.ResourceSummaryResponse;
import com.lab.resources.ResourceType;
import java.util.List;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Root;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

class ResourceSearchServiceTest {
    private static final ResourceSearchCriteria NO_FILTERS = new ResourceSearchCriteria(
            null, null, null, null, null, null, null, null, null, null, null, null);

    private final ResourceRepository resources = mock(ResourceRepository.class);
    private final MaintenanceWindowRepository maintenanceWindows = mock(MaintenanceWindowRepository.class);

    @Test
    void asksEveryStrategyAndSortsByName() {
        SearchStrategy used = mock(SearchStrategy.class);
        SearchStrategy unused = mock(SearchStrategy.class);
        when(used.toSpecification(NO_FILTERS)).thenReturn((root, query, cb) -> null);
        ResourceSearchService service = new ResourceSearchService(List.of(used, unused), resources, maintenanceWindows);

        assertThat(service.search(NO_FILTERS)).isEmpty();

        verify(used).toSpecification(NO_FILTERS);
        verify(unused).toSpecification(NO_FILTERS);
        verify(resources).findAll(any(Specification.class), eq(Sort.by("name")));
        verify(maintenanceWindows, never()).findActiveResourceIds(any(), any());
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void alwaysHidesDeletedAndInactiveResources() {
        ResourceSearchService service = new ResourceSearchService(List.of(), resources, maintenanceWindows);
        service.search(NO_FILTERS);
        ArgumentCaptor<Specification<Resource>> used = ArgumentCaptor.forClass(Specification.class);
        verify(resources).findAll(used.capture(), any(Sort.class));

        Root<Resource> root = mock(Root.class);
        CriteriaBuilder cb = mock(CriteriaBuilder.class);
        Path deleted = mock(Path.class);
        Path status = mock(Path.class);
        when(root.get("deleted")).thenReturn(deleted);
        when(root.get("status")).thenReturn(status);
        used.getValue().toPredicate(root, mock(CriteriaQuery.class), cb);

        verify(cb).isFalse(deleted);
        verify(cb).notEqual(status, ResourceStatus.INACTIVE);
    }

    @Test
    void escapesLikeWildcardsSoTheyMatchLiterally() {
        assertThat(LikePatterns.containsPattern(" 50%_\\ Lab ")).isEqualTo("%50\\%\\_\\\\ lab%");
    }

    @Test
    @SuppressWarnings("unchecked")
    void showsResourcesInsideAMaintenanceWindowAsUnderMaintenance() {
        Resource lab = resource(1L, "SE Lab 1");
        Resource room = resource(5L, "Meeting Room M-12");
        when(resources.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of(room, lab));
        when(maintenanceWindows.findActiveResourceIds(eq(List.of(5L, 1L)), any())).thenReturn(List.of(1L));
        ResourceSearchService service = new ResourceSearchService(List.of(), resources, maintenanceWindows);

        List<ResourceSummaryResponse> found = service.search(NO_FILTERS);

        assertThat(found).extracting(ResourceSummaryResponse::name, ResourceSummaryResponse::status).containsExactly(
                tuple("Meeting Room M-12", ResourceStatus.AVAILABLE),
                tuple("SE Lab 1", ResourceStatus.UNDER_MAINTENANCE));
    }

    @Test
    void strategiesIgnoreCriteriaTheyDoNotUse() {
        List<SearchStrategy> strategies = List.of(new NameSearchStrategy(), new TypeSearchStrategy(),
                new FacultySearchStrategy(), new DepartmentSearchStrategy(), new LocationSearchStrategy(), new CapacitySearchStrategy(),
                new SpecsSearchStrategy());
        ResourceSearchCriteria blankText = new ResourceSearchCriteria(" ", null, null, null, "", null, "  ",
                null, null, null, false, false);
        ResourceSearchCriteria everyFilter = new ResourceSearchCriteria(
                "lab", ResourceType.LABORATORY, 2L, 1L, "Building A", 10, "testing",
                null, null, null, null, null);

        assertThat(strategies).allSatisfy(strategy -> {
            assertThat(strategy.toSpecification(NO_FILTERS)).isNull();
            assertThat(strategy.toSpecification(blankText)).isNull();
            assertThat(strategy.toSpecification(everyFilter)).isNotNull();
        });
    }

    @Test
    @SuppressWarnings("unchecked")
    void dropsResourcesThatAStrategyDoesNotMatch() {
        Resource free = resource(1L, "Free");
        Resource booked = resource(2L, "Booked");
        when(resources.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of(booked, free));
        SearchStrategy onlyFree = new SearchStrategy() {
            @Override
            public boolean matches(Resource resource, ResourceSearchCriteria criteria) {
                return resource == free;
            }
        };
        ResourceSearchService service = new ResourceSearchService(List.of(onlyFree), resources, maintenanceWindows);

        assertThat(service.search(NO_FILTERS)).extracting(ResourceSummaryResponse::name).containsExactly("Free");
    }

    private static Resource resource(Long id, String name) {
        Resource resource = mock(Resource.class);
        when(resource.getId()).thenReturn(id);
        when(resource.getName()).thenReturn(name);
        when(resource.getStatus()).thenReturn(ResourceStatus.AVAILABLE);
        return resource;
    }
}
