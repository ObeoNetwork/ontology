/*******************************************************************************
 * Copyright (c) 2026 Obeo.
 * This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v2.0
 * which accompanies this distribution, and is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 *     Obeo - initial API and implementation
 *******************************************************************************/
package fr.obeo.ontology.services.representations.diagrams;

import fr.obeo.ontology.services.representations.EntityJavaService;

import java.text.MessageFormat;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.eclipse.sirius.components.collaborative.diagrams.DiagramContext;
import org.eclipse.sirius.components.core.api.IEditingContext;
import org.eclipse.sirius.components.core.api.IIdentityService;
import org.eclipse.sirius.components.core.api.IObjectSearchService;
import org.eclipse.sirius.components.diagrams.CollapsingState;
import org.eclipse.sirius.components.diagrams.Node;
import org.eclipse.sirius.components.diagrams.ViewCreationRequest;
import org.obeonetwork.dsl.entity.Entity;
import org.obeonetwork.dsl.environment.Reference;

/**
 * Java service for Diagram.
 *
 * @author lfasani
 */
public class DiagramJavaService {
    private final EntityJavaService entityJavaService;

    private final IObjectSearchService objectSearchService;

    private final IIdentityService identityService;

    public DiagramJavaService(EntityJavaService entityJavaService, IObjectSearchService objectSearchService, IIdentityService identityService) {
        this.entityJavaService = entityJavaService;
        this.objectSearchService = objectSearchService;
        this.identityService = identityService;
    }

    /**
     * Returns all semantic elements contained in diagram.
     */
    public List<Entity> getAllEntitiesInDiagram(IEditingContext editingContext, DiagramContext diagramContext) {
        return Optional.ofNullable(diagramContext)
                .map(this::getCurrentEntityIdsInDiagram).orElseGet(Collections::emptySet).stream()
                .flatMap(targetObjectId -> objectSearchService.getObject(editingContext, targetObjectId).stream())
                .filter(Entity.class::isInstance)
                .map(Entity.class::cast)
                .toList();
    }

    private Set<String> getCurrentEntityIdsInDiagram(DiagramContext diagramContext) {
        List<String> viewDeletionIds = diagramContext.viewDeletionRequests().stream()
                .map(viewDeletionRequest -> viewDeletionRequest.getElementId())
                .toList();
        Set<String> entityIds = diagramContext.getDiagram().getNodes().stream()
                .filter(node -> !viewDeletionIds.contains(node.getId()))
                .map(Node::getTargetObjectId)
                .collect(Collectors.toSet());

        entityIds.addAll(diagramContext.viewCreationRequests().stream()
                .map(ViewCreationRequest::getTargetObjectId)
                .toList());

        return entityIds;
    }

    public Object getFirstSuperTypeInDiagram(Entity entity, IEditingContext editingContext, DiagramContext diagramContext) {
        Set<String> nodeTargetObjectIds = getCurrentEntityIdsInDiagram(diagramContext);
        return entityJavaService.getSuperEntities(entity).stream()
                .map(identityService::getId)
                .filter(nodeTargetObjectIds::contains)
                .findFirst()
                .flatMap(id -> objectSearchService.getObject(editingContext, id))
                .orElse(null);
    }

    /**
     * Returns references of all semantic elements contained in diagram.
     */
    public Set<Reference> getReferencesOfAllEntitiesInDiagram(IEditingContext editingContext, DiagramContext diagramContext) {
        return getAllEntitiesInDiagram(editingContext, diagramContext).stream()
                .flatMap(entity -> entity.getReferences().stream())
                .collect(Collectors.toSet());
    }

    /**
     * Returns the first represented sub-entities on each inheritance branch of the reference source, only when the source itself is not represented.
     */
    public List<Entity> getInheritedReferenceEdgeSourceInDiagram(Reference reference, DiagramContext diagramContext) {
        Set<String> nodeTargetObjectIds = getCurrentEntityIdsInDiagram(diagramContext);
        return getInheritedReferenceEdgeSourceInDiagram(reference, nodeTargetObjectIds);
    }

    /**
     * Returns the first represented sub-entities on each inheritance branch of the reference source, only when the source itself is not represented.
     */
    private List<Entity> getInheritedReferenceEdgeSourceInDiagram(Reference reference, Set<String> nodeTargetObjectIds) {
        if (reference.getContainingType() instanceof Entity entity && !nodeTargetObjectIds.contains(this.identityService.getId(entity))) {
            return this.entityJavaService.getSubEntities(entity).stream()
                    .flatMap(subEntity -> this.searchEntitiesFromSubTypes(subEntity, nodeTargetObjectIds).stream())
                    .toList();
        }
        return List.of();
    }

    public List<Reference> getInheritedReferencesNotDisplayedBySuperEntityNode(Entity entity, DiagramContext diagramContext) {
        Set<String> nodeTargetObjectIds = getCurrentEntityIdsInDiagram(diagramContext);

        return getInheritedReferencesNotDisplayedBySuperEntityNode(entity, nodeTargetObjectIds);
    }

    public List<Reference> getInheritedReferencesNotDisplayedBySuperEntityNodeForSynchronizedDiagram(Entity entity, DiagramContext diagramContext, IEditingContext editingContext) {
        Set<String> nodeTargetObjectIds = objectSearchService.getObject(editingContext, diagramContext.diagram().getTargetObjectId())
                .filter(Entity.class::isInstance)
                .map(Entity.class::cast)
                .map(diagramEntity -> {
                    return entityJavaService.getEntitiesRelatedToEntityReferences(diagramEntity).stream()
                            .map(identityService::getId)
                            .collect(Collectors.toSet());
                })
                .orElse(Set.of());

        return getInheritedReferencesNotDisplayedBySuperEntityNode(entity, nodeTargetObjectIds);
    }

    private List<Reference> getInheritedReferencesNotDisplayedBySuperEntityNode(Entity entity, Set<String> nodeTargetObjectIds) {
        List<String> superTypesIds = entityJavaService.getSuperEntities(entity).stream().map(identityService::getId).toList();
        return entityJavaService.getInheritedReferences(entity).stream()
                .filter(reference -> {
                    String owningEntityId = identityService.getId(reference.getContainingType());
                    boolean owningTypeNotPresent = !nodeTargetObjectIds.contains(owningEntityId);

                    boolean subTypeOfOwningTypeNotPresent = superTypesIds.stream()
                            .takeWhile(superTypeId -> !superTypeId.equals(owningEntityId))
                            .noneMatch(nodeTargetObjectIds::contains);

                    boolean targetNodeIsNotPresent = !nodeTargetObjectIds.contains(identityService.getId(reference.getReferencedType()));

                    return owningTypeNotPresent && subTypeOfOwningTypeNotPresent && targetNodeIsNotPresent;
                })
                .toList();
    }

    public List<Reference> getDirectReferencesNotDisplayedAsEdge(Entity entity, DiagramContext diagramContext) {
        Set<String> nodeTargetObjectIds = getCurrentEntityIdsInDiagram(diagramContext);

        return getDirectReferencesNotDisplayedAsEdge(entity, nodeTargetObjectIds);
    }

    public List<Reference> getDirectReferencesNotDisplayedAsEdgeForSynchronizedDiagram(Entity entity, DiagramContext diagramContext, IEditingContext editingContext) {
        Set<String> nodeTargetObjectIds = objectSearchService.getObject(editingContext, diagramContext.diagram().getTargetObjectId())
                .filter(Entity.class::isInstance)
                .map(Entity.class::cast)
                .map(diagramEntity -> {
                    return entityJavaService.getEntitiesRelatedToEntityReferences(diagramEntity).stream()
                            .map(identityService::getId)
                            .collect(Collectors.toSet());

                })
                .orElse(Set.of());
        return getDirectReferencesNotDisplayedAsEdge(entity, nodeTargetObjectIds);
    }

    private List<Reference> getDirectReferencesNotDisplayedAsEdge(Entity entity, Set<String> nodeTargetObjectIds) {
        return entity.getOwnedReferences().stream()
                .filter(reference -> {
                    return !nodeTargetObjectIds.contains(identityService.getId(reference.getReferencedType()));
                })
                .toList();
    }

    private List<Entity> searchEntitiesFromSubTypes(Entity entity, Set<String> nodeTargetObjectIds) {
        if (nodeTargetObjectIds.contains(this.identityService.getId(entity))) {
            return List.of(entity);
        }

        return this.entityJavaService.getSubEntities(entity).stream()
                .flatMap(subEntity -> this.searchEntitiesFromSubTypes(subEntity, nodeTargetObjectIds).stream())
                .toList();
    }

    public String getAttributesContainerLabel(Entity entity, CollapsingState collapsingState) {
        if (CollapsingState.COLLAPSED.equals(collapsingState)) {
            return MessageFormat.format("Attributes ({0})", entity.getOwnedAttributes().size());
        } else {
            return "Attributes";
        }
    }
}
