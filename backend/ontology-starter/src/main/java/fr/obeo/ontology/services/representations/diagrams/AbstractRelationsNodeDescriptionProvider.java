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

import fr.obeo.ontology.services.representations.providers.EntityColors;
import fr.obeo.ontology.services.representations.providers.ViewOntologyPaletteFactory;

import java.util.ArrayList;

import org.eclipse.sirius.components.view.builder.generated.diagram.DiagramBuilders;
import org.eclipse.sirius.components.view.builder.generated.diagram.NodeDescriptionBuilder;
import org.eclipse.sirius.components.view.builder.generated.diagram.NodePaletteBuilder;
import org.eclipse.sirius.components.view.builder.generated.view.ChangeContextBuilder;
import org.eclipse.sirius.components.view.builder.generated.view.ViewBuilders;
import org.eclipse.sirius.components.view.builder.providers.IColorProvider;
import org.eclipse.sirius.components.view.builder.providers.INodeDescriptionProvider;
import org.eclipse.sirius.components.view.diagram.ConditionalInsideLabelStyle;
import org.eclipse.sirius.components.view.diagram.ConditionalNodeStyle;
import org.eclipse.sirius.components.view.diagram.DeleteTool;
import org.eclipse.sirius.components.view.diagram.HeaderSeparatorDisplayMode;
import org.eclipse.sirius.components.view.diagram.InsideLabelPosition;
import org.eclipse.sirius.components.view.diagram.InsideLabelStyle;
import org.eclipse.sirius.components.view.diagram.LabelOverflowStrategy;
import org.eclipse.sirius.components.view.diagram.LabelTextAlign;
import org.eclipse.sirius.components.view.diagram.NodeDescription;
import org.eclipse.sirius.components.view.diagram.RectangularNodeStyleDescription;
import org.eclipse.sirius.components.view.diagram.SynchronizationPolicy;

/**
 * Abstract class for relations diagram node description providers.
 *
 * @author ntinsalhi
 */
public abstract class AbstractRelationsNodeDescriptionProvider extends AbstractDescriptionProvider implements INodeDescriptionProvider {
    public static final int DEFAULT_ENTITY_NODE_HEIGHT = 180;

    public static final int DEFAULT_ENTITY_NODE_WIDTH = 100;

    public static final String ATTRIBUTE_ITEM_NODE = "AttributeItemNode";

    public static final String ATTRIBUTE_CONTAINER_NODE = "AttributeContainerNode";

    public static final String INHERITED_REFERENCE_ITEM_NODE = "InheritedReferenceItemNode";

    public static final String INHERITED_REFERENCE_CONTAINER_NODE = "InheritedReferenceContainerNode";

    private static final String AQL_TRUE = "aql:true";

    protected final ViewBuilders viewBuilderHelper = new ViewBuilders();

    private final DiagramBuilders diagramBuilderHelper = new DiagramBuilders();

    protected NodePaletteBuilder createEntityNodePaletteBuilder() {
        return this.diagramBuilderHelper.newNodePalette()
                .labelEditTool(new DiagramBuilders().newLabelEditTool()
                        .name("Label Edit Tool")
                        .body(new ChangeContextBuilder()
                                .expression("aql:self.defaultEditLabel(newLabel)")
                                .build())
                        .build())
                .deleteTool(this.deleteFromModelTool());
    }

    private DeleteTool deleteFromModelTool() {
        var changeContext = this.viewBuilderHelper.newChangeContext()
                .expression("aql:self.deleteEntity()")
                .build();

        var isOtherEntityIf = this.viewBuilderHelper.newIf()
                .conditionExpression("aql:self.canUseDeleteFromModelTool(diagramContext)")
                .children(changeContext)
                .build();

        return new DiagramBuilders().newDeleteTool()
                .body(isOtherEntityIf)
                .build();
    }

    public NodeDescriptionBuilder entityNodeDescriptionBuilder(IColorProvider colorProvider, SynchronizationPolicy policy) {
        var nodeStyles = new ArrayList<ConditionalNodeStyle>();
        var labelStyles = new ArrayList<ConditionalInsideLabelStyle>();
        var levels = ViewOntologyPaletteFactory.ENTITY_COLORS;
        // The last palette entry also covers deeper hierarchies in imported models.
        for (int level = 0; level < levels.size() - 1; level++) {
            var colors = levels.get(level);
            String condition = "aql:self.getEntityLevel() = " + level;
            if (policy == SynchronizationPolicy.SYNCHRONIZED) {
                nodeStyles.add(this.conditionalEntityStyle(colorProvider, colors, condition + " and self.isMainEntity(diagramContext)", true));
            }
            nodeStyles.add(this.conditionalEntityStyle(colorProvider, colors, condition, false));
            labelStyles.add(this.diagramBuilderHelper.newConditionalInsideLabelStyle()
                    .condition(condition)
                    .style(this.entityLabelStyle(colorProvider, colors))
                    .build());
        }
        if (policy == SynchronizationPolicy.SYNCHRONIZED) {
            nodeStyles.add(this.conditionalEntityStyle(colorProvider, levels.getLast(), "aql:self.isMainEntity(diagramContext)", true));
        }
        return this.diagramBuilderHelper.newNodeDescription()
                .domainType(ENTITY_ENTITY)
                .synchronizationPolicy(policy)
                .insideLabel(this.diagramBuilderHelper.newInsideLabelDescription()
                        .labelExpression("aql:self.name")
                        .style(this.entityLabelStyle(colorProvider, levels.getLast()))
                        .conditionalStyles(labelStyles.toArray(ConditionalInsideLabelStyle[]::new))
                        .position(InsideLabelPosition.TOP_CENTER)
                        .textAlign(LabelTextAlign.CENTER)
                        .overflowStrategy(LabelOverflowStrategy.WRAP)
                        .build())
                .style(this.entityStyle(colorProvider, levels.getLast(), false))
                .conditionalStyles(nodeStyles.toArray(ConditionalNodeStyle[]::new));
    }

    private InsideLabelStyle entityLabelStyle(IColorProvider colorProvider, EntityColors colors) {
        return this.diagramBuilderHelper.newInsideLabelStyle()
                .labelColor(colorProvider.getColor(colors.text()))
                .borderSize(0)
                .headerSeparatorDisplayMode(HeaderSeparatorDisplayMode.IF_CHILDREN)
                .withHeader(true)
                .build();
    }

    private ConditionalNodeStyle conditionalEntityStyle(IColorProvider colorProvider, EntityColors colors, String condition, boolean mainEntity) {
        return this.diagramBuilderHelper.newConditionalNodeStyle()
                .condition(condition)
                .style(this.entityStyle(colorProvider, colors, mainEntity))
                .build();
    }

    private RectangularNodeStyleDescription entityStyle(IColorProvider colorProvider, EntityColors colors, boolean mainEntity) {
        var layout = this.diagramBuilderHelper.newListLayoutStrategyDescription();
        if (mainEntity) {
            layout.topGapExpression("2");
        }
        return this.diagramBuilderHelper.newRectangularNodeStyleDescription()
                .background(colorProvider.getColor(colors.background()))
                .borderColor(colorProvider.getColor(colors.stroke()))
                .borderSize(mainEntity ? 3 : 1)
                .childrenLayoutStrategy(layout.build())
                .build();
    }

    private NodeDescription attributeItemNodeDescription() {
        var attributeInsideLabelStyle = new DiagramBuilders()
                .newInsideLabelStyle()
                .fontSize(8)
                .showIconExpression(AQL_TRUE)
                .borderSize(0)
                .build();

        var attributeItemLabel = this.diagramBuilderHelper.newInsideLabelDescription()
                .labelExpression("aql:self.getAttributeItemLabel()")
                .textAlign(LabelTextAlign.LEFT)
                .position(InsideLabelPosition.MIDDLE_LEFT)
                .style(attributeInsideLabelStyle)
                .overflowStrategy(LabelOverflowStrategy.WRAP)
                .build();

        var nodeStyle = this.diagramBuilderHelper.newIconLabelNodeStyleDescription().build();

        return this.diagramBuilderHelper.newNodeDescription()
                .name(ATTRIBUTE_ITEM_NODE)
                .domainType(ENVIRONMENT_ATTRIBUTE)
                .synchronizationPolicy(SynchronizationPolicy.SYNCHRONIZED)
                .semanticCandidatesExpression("aql:self.getEntityAttributes()")
                .insideLabel(attributeItemLabel)
                .style(nodeStyle)
                .build();
    }

    protected NodeDescription attributesContainerNodeDescription(IColorProvider colorProvider) {
        var container = this.containerNodeDescription(ATTRIBUTE_CONTAINER_NODE, "aql:self.getAttributesContainerLabel(collapsingState)", new NodeDescription[] { this.attributeItemNodeDescription() },
                colorProvider);

        container.setCollapsible(true);
        container.setIsCollapsedByDefaultExpression(AQL_TRUE);
        container.setPreconditionExpression("aql:self.getEntityAttributes()->notEmpty()");
        return container;
    }

    protected NodeDescription directReferenceItemNodeDescription(String semanticCandidateExpression) {
        var labelStyle = this.diagramBuilderHelper.newInsideLabelStyle()
                .fontSize(8)
                .italic(false)
                .showIconExpression(AQL_TRUE)
                .borderSize(0)
                .build();

        var label = this.diagramBuilderHelper.newInsideLabelDescription()
                .labelExpression("aql:self.getFullReferenceItemLabel()")
                .textAlign(LabelTextAlign.LEFT)
                .position(InsideLabelPosition.MIDDLE_LEFT)
                .style(labelStyle)
                .overflowStrategy(LabelOverflowStrategy.WRAP)
                .build();

        return this.diagramBuilderHelper.newNodeDescription()
                .name(INHERITED_REFERENCE_ITEM_NODE)
                .domainType(ENVIRONMENT_REFERENCE)
                .synchronizationPolicy(SynchronizationPolicy.SYNCHRONIZED)
                .semanticCandidatesExpression(semanticCandidateExpression)
                .insideLabel(label)
                .style(this.diagramBuilderHelper.newIconLabelNodeStyleDescription().build())
                .build();
    }

    protected NodeDescription inheritedReferenceItemNodeDescription(String semanticCandidateExpression) {
        var labelStyle = this.diagramBuilderHelper.newInsideLabelStyle()
                .fontSize(8)
                .italic(true)
                .showIconExpression(AQL_TRUE)
                .borderSize(0)
                .build();

        var label = this.diagramBuilderHelper.newInsideLabelDescription()
                .labelExpression("aql:self.getFullReferenceItemLabel()")
                .textAlign(LabelTextAlign.LEFT)
                .position(InsideLabelPosition.MIDDLE_LEFT)
                .style(labelStyle)
                .overflowStrategy(LabelOverflowStrategy.WRAP)
                .build();

        return this.diagramBuilderHelper.newNodeDescription()
                .name(INHERITED_REFERENCE_ITEM_NODE)
                .domainType(ENVIRONMENT_REFERENCE)
                .synchronizationPolicy(SynchronizationPolicy.SYNCHRONIZED)
                .semanticCandidatesExpression(semanticCandidateExpression)
                .insideLabel(label)
                .style(this.diagramBuilderHelper.newIconLabelNodeStyleDescription().build())
                .build();
    }

    protected NodeDescription containerNodeDescription(String name, String heading, NodeDescription[] itemDescription, IColorProvider colorProvider) {
        var containerItemLabel = this.diagramBuilderHelper.newInsideLabelDescription()
                .labelExpression(heading)
                .textAlign(LabelTextAlign.CENTER)
                .position(InsideLabelPosition.TOP_CENTER)
                .style(new DiagramBuilders()
                        .newInsideLabelStyle()
                        .fontSize(10)
                        .borderSize(0)
                        .italic(true)
                        .headerSeparatorDisplayMode(HeaderSeparatorDisplayMode.NEVER)
                        .withHeader(true)
                        .showIconExpression("aql:false")
                        .build())
                .overflowStrategy(LabelOverflowStrategy.WRAP)
                .build();

        var containerChildrenNodesLayoutStrategy = this.diagramBuilderHelper
                .newListLayoutStrategyDescription()
                .bottomGapExpression("4")
                .build();

        var nodeStyle = this.diagramBuilderHelper.newRectangularNodeStyleDescription()
                .background(colorProvider.getColor(ViewOntologyPaletteFactory.COLOR_TRANSPARENT))
                .childrenLayoutStrategy(containerChildrenNodesLayoutStrategy)
                .build();

        return this.diagramBuilderHelper.newNodeDescription()
                .name(name)
                .domainType(ENTITY_ENTITY)
                .synchronizationPolicy(SynchronizationPolicy.SYNCHRONIZED)
                .semanticCandidatesExpression("aql:self")
                .childrenDescriptions(itemDescription)
                .collapsible(false)
                .isCollapsedByDefaultExpression("aql:false")
                .insideLabel(containerItemLabel)
                .defaultWidthExpression(String.valueOf(DEFAULT_ENTITY_NODE_HEIGHT))
                .defaultHeightExpression(String.valueOf(20))
                .style(nodeStyle)
                .build();
    }
}
