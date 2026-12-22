# Application metamodel

The application's EMF metamodel defines the concepts used in its models. Its definitions come from two sources.

- The Maven dependencies `org.obeonetwork.dsl.entity`, `org.obeonetwork.dsl.environment` and `org.obeonetwork.dsl.technicalid`.
- The Java classes in `backend/ontology-model/src/main/java/fr/obeo/ontology/ontologymm`.

The application manages instances of `org.obeonetwork.dsl.entity.Entity`.
An entity can inherit from another entity through `Entity.superType`.
An entity without a supertype is a **core entity**.

An entity can own instances of the following types.

- `org.obeonetwork.dsl.environment.Reference` represents a relationship from the owning entity (`Reference.containingType`) to the target entity (`Reference.referencedType`).
- `org.obeonetwork.dsl.environment.Attribute` represents an attribute of the entity.
- `org.obeonetwork.dsl.environment.Annotation` contains a title and a body. The application calls each annotation a **comment**.

# OWL export

`OntologyToOWLModelConverter` and the other classes in `backend/ontology-owl/src/main/java/fr/obeo/ontology/owl/download` convert the in-memory Java model to an OWL model using Apache Jena 5.5.0.
Use the `org.apache.jena.ontology` API wherever possible.

The exporter serializes the OWL model in `RDF/XML-ABBREV` format. Denodo should be able to import the resulting file without errors.

| Model element | OWL representation |
| --- | --- |
| `Entity` | `owl:Class` |
| `Reference` | `owl:ObjectProperty` |
| `Attribute` | `owl:DatatypeProperty` |

`Property.getMultiplicity()` defines the cardinality of both references and attributes.

Each OWL class must include the entity's annotations as RDF comments. Preserve the title and body of each comment together. Do not export annotations as datatype properties.
