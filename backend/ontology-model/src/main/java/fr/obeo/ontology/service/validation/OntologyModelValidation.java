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
package fr.obeo.ontology.service.validation;

import fr.obeo.ontology.ontologymm.OrganizationInformation;
import fr.obeo.ontology.service.validation.api.IOntologyModelValidation;

import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.sirius.components.core.api.ILabelService;
import org.obeonetwork.dsl.entity.Entity;
import org.obeonetwork.dsl.entity.Root;
import org.obeonetwork.dsl.environment.Annotation;
import org.obeonetwork.dsl.environment.Attribute;
import org.obeonetwork.dsl.environment.MetaDataContainer;
import org.obeonetwork.dsl.environment.Namespace;
import org.obeonetwork.dsl.environment.Reference;
import org.obeonetwork.dsl.environment.StructuredType;
import org.obeonetwork.dsl.environment.Type;
import org.obeonetwork.dsl.environment.TypesDefinition;
import org.springframework.stereotype.Service;

/**
 * Validate the ontology model.
 *
 * @author lfasani
 */
@Service
public class OntologyModelValidation implements IOntologyModelValidation {
    private final ILabelService labelService;

    public OntologyModelValidation(ILabelService labelService) {
        this.labelService = labelService;
    }

    /**
     * Severity of the status.
     */
    public enum Severity {
        ERROR,
        WARNING,
        INFORMATION
    }

    /**
     * A validation status.
     */
    public record ValidationStatus(Severity severity, String message) {

        public ValidationStatus {
            Objects.requireNonNull(severity);
            Objects.requireNonNull(message);
        }
    }

    @Override
    public List<ValidationStatus> validate(EObject rootObject) {
        List<ValidationStatus> statuses = new ArrayList<>();

        if (rootObject instanceof Root root) {
            List<Entity> entities = collectEntities(root);
            if (entities.isEmpty()) {
                statuses.add(new ValidationStatus(Severity.WARNING, "The ontology does not contain any entity."));
            }

            validateEntityNames(entities, statuses);
            entities.forEach(entity -> validateEntity(entity, statuses));
        } else if (rootObject instanceof OrganizationInformation organizationInformation) {
            validateBusinessDomain(organizationInformation, statuses);
        }

        return List.copyOf(statuses);
    }

    private void validateBusinessDomain(OrganizationInformation organizationInformation, List<ValidationStatus> statuses) {
        Map<String, Integer> occurrencesByName = new HashMap<>();
        organizationInformation.getBusinessDomains()
                .forEach(bd -> {
                    String type = "Functional Area";
                    checkName(bd, bd.getName(), type, statuses);
                    checkDescription(bd, bd.getName(), type, statuses);
                });

        organizationInformation.getDataSources()
                .forEach(bd -> {
                    String type = "Data Source";
                    checkCode(bd, bd.getCode(), type, statuses);
                    checkName(bd, bd.getName(), type, statuses);
                    checkDescription(bd, bd.getDescription(), type, statuses);
                });

        organizationInformation.getDataOwners()
                .forEach(bd -> {
                    String type = "Data Owner";
                    checkCode(bd, bd.getCode(), type, statuses);
                    checkName(bd, bd.getName(), type, statuses);
                    checkDescription(bd, bd.getDescription(), type, statuses);
                });
    }

    private void checkCode(EObject eObject, String code, String type, List<ValidationStatus> statuses) {
        if (isBlank(code)) {
            statuses.add(new ValidationStatus(Severity.ERROR, MessageFormat.format("{0} {1} has no code.", type, getDisplayName(eObject))));
        }
    }

    private void checkName(EObject eObject, String name, String type, List<ValidationStatus> statuses) {
        if (isBlank(name)) {
            statuses.add(new ValidationStatus(Severity.ERROR, MessageFormat.format("{0} {1} has no name.", type, getDisplayName(eObject))));
        }
    }

    private void checkDescription(EObject eObject, String description, String type, List<ValidationStatus> statuses) {
        if (isBlank(description)) {
            statuses.add(new ValidationStatus(Severity.WARNING, MessageFormat.format("{0} {1} has no description.", type, getDisplayName(eObject))));
        }
    }

    private void validateEntityNames(List<Entity> entities, List<ValidationStatus> statuses) {
        Map<String, Integer> occurrencesByName = new HashMap<>();
        entities.stream()
                .map(Entity::getName)
                .filter(name -> !isBlank(name))
                .map(String::trim)
                .forEach(name -> occurrencesByName.merge(name, 1, Integer::sum));

        occurrencesByName.entrySet().stream()
                .filter(entry -> entry.getValue() > 1)
                .forEach(entry -> statuses.add(new ValidationStatus(Severity.ERROR, MessageFormat.format("Several entities are named {0}.", entry.getKey()))));
    }

    private void validateEntity(Entity entity, List<ValidationStatus> statuses) {
        String entityName = getDisplayName(entity);
        if (isBlank(entity.getName())) {
            statuses.add(new ValidationStatus(Severity.ERROR, MessageFormat.format("An entity has no name: {0}.", getQualifiedName(entity))));
        }
        if (isBlank(entity.getDescription())) {
            statuses.add(new ValidationStatus(Severity.WARNING, MessageFormat.format("Entity {0} has no description.", entityName)));
        }

        validateAttributeNames(entity.getOwnedAttributes(), statuses, entityName);
        validateReferenceNames(entity.getOwnedReferences(), statuses, entityName);

        entity.getOwnedAttributes().forEach(attribute -> validateAttribute(entityName, attribute, statuses));
        entity.getOwnedReferences().forEach(reference -> validateReference(entityName, reference, statuses));
        validateAnnotations(entityName, entity.getMetadatas(), statuses);
    }

    private void validateReferenceNames(List<Reference> references, List<ValidationStatus> statuses, String entityName) {
        Map<String, Integer> occurrencesByName = new HashMap<>();
        references.stream()
                .map(reference -> "'" + reference.getName() + "' with type '" + Optional.ofNullable(reference.getReferencedType()).map(Type::getName).orElse("") + "'")
                .filter(name -> !isBlank(name))
                .map(String::trim)
                .forEach(name -> occurrencesByName.merge(name, 1, Integer::sum));

        occurrencesByName.entrySet().stream()
                .filter(entry -> entry.getValue() > 1)
                .forEach(entry -> statuses.add(new ValidationStatus(Severity.ERROR, "Several references are named " + entry.getKey() + " in entity '" + entityName + "'.")));
    }

    private void validateAttributeNames(List<Attribute> attributes, List<ValidationStatus> statuses, String entityName) {
        Map<String, Integer> occurrencesByName = new HashMap<>();
        attributes.stream()
                .map(Attribute::getName)
                .filter(name -> !isBlank(name))
                .map(String::trim)
                .forEach(name -> occurrencesByName.merge(name, 1, Integer::sum));

        occurrencesByName.entrySet().stream()
                .filter(entry -> entry.getValue() > 1)
                .forEach(entry -> statuses.add(new ValidationStatus(Severity.ERROR, "Several attributes are named '" + entry.getKey() + "' in entity '" + entityName + "'.")));
    }

    private void validateAttribute(String entityName, Attribute attribute, List<ValidationStatus> statuses) {
        String attributeName = getDisplayName(attribute);
        if (isBlank(attribute.getName())) {
            statuses.add(new ValidationStatus(Severity.ERROR, "Entity '" + entityName + "' owns an attribute without a name."));
        }
        if (isBlank(attribute.getDescription())) {
            statuses.add(new ValidationStatus(Severity.WARNING, MessageFormat.format("Attribute {0} of entity {1} has no description.", attributeName, entityName)));
        }
        if (attribute.getType() == null) {
            statuses.add(new ValidationStatus(Severity.WARNING, MessageFormat.format("Attribute {0} of entity {1} has no type.", attributeName, entityName)));
        }
        if (attribute.getMultiplicity() == null) {
            statuses.add(new ValidationStatus(Severity.INFORMATION, MessageFormat.format("Attribute {0} of entity {1} has no cardinality.", attributeName, entityName)));
        }
    }

    private void validateReference(String entityName, Reference reference, List<ValidationStatus> statuses) {
        String referenceName = getDisplayName(reference);
        if (isBlank(reference.getName())) {
            statuses.add(new ValidationStatus(Severity.ERROR, "Entity '" + entityName + "' owns a reference without a name."));
        }
        if (isBlank(reference.getDescription())) {
            statuses.add(new ValidationStatus(Severity.WARNING, MessageFormat.format("Reference {0} of entity {1} has no description.", referenceName, entityName)));
        }
        if (reference.getReferencedType() == null) {
            statuses.add(new ValidationStatus(Severity.ERROR, MessageFormat.format("Reference {0} of entity {1} has no type.", referenceName, entityName)));
        }
        if (reference.getMultiplicity() == null) {
            statuses.add(new ValidationStatus(Severity.INFORMATION, MessageFormat.format("Reference {0} of entity {1} has no cardinality.", referenceName, entityName)));
        }
    }

    private void validateAnnotations(String entityName, MetaDataContainer metadatas, List<ValidationStatus> statuses) {
        Optional.ofNullable(metadatas)
                .stream()
                .flatMap(metaDataContainer -> metaDataContainer.getMetadatas().stream())
                .filter(Annotation.class::isInstance)
                .map(Annotation.class::cast)
                .filter(annotation -> isBlank(annotation.getTitle()) || isBlank(annotation.getBody()))
                .forEach(annotation -> statuses.add(new ValidationStatus(Severity.INFORMATION,
                        "An annotation of entity '" + entityName + "' should have both a title and a body.")));
    }

    private List<Entity> collectEntities(Root root) {
        List<Entity> entities = new ArrayList<>();
        collectTypes(root, entities);
        root.getOwnedNamespaces().forEach(namespace -> collectNamespace(namespace, entities));
        return entities;
    }

    private void collectNamespace(Namespace namespace, List<Entity> entities) {
        collectTypes(namespace, entities);
        namespace.getOwnedNamespaces().forEach(childNamespace -> collectNamespace(childNamespace, entities));
    }

    private void collectTypes(TypesDefinition typesDefinition, List<Entity> entities) {
        typesDefinition.getTypes().stream()
                .filter(Entity.class::isInstance)
                .map(Entity.class::cast)
                .forEach(entities::add);
    }

    private String getDisplayName(Object object) {
        return "\"" + labelService.getStyledLabel(object).toString() + "\"";
    }

    private String getQualifiedName(Entity entity) {
        List<String> superTypeNames = new ArrayList<>();
        superTypeNames.add(labelService.getStyledLabel(entity).toString());
        Set<StructuredType> visitedSuperTypes = new LinkedHashSet<>();
        StructuredType superType = entity.getSupertype();
        while (superType != null && visitedSuperTypes.add(superType)) {
            superTypeNames.add(labelService.getStyledLabel(superType).toString());
            superType = superType.getSupertype();
        }

        if (superTypeNames.isEmpty()) {
            return "";
        }
        return MessageFormat.format("\"{0}\"", String.join(" > ", superTypeNames));
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
