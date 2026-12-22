/*******************************************************************************
 * Copyright (c) 2025, 2026 Obeo.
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
package fr.obeo.ontology.services.representations.providers;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.sirius.components.view.ColorPalette;
import org.eclipse.sirius.components.view.FixedColor;
import org.eclipse.sirius.components.view.TextStyleDescription;
import org.eclipse.sirius.components.view.TextStylePalette;
import org.eclipse.sirius.components.view.builder.generated.view.ViewBuilders;
import org.eclipse.sirius.components.view.builder.providers.DefaultColorPalettesProvider;

/**
 * Creates the palette used by ontology views.
 *
 * @author lfasani
 */
public class ViewOntologyPaletteFactory {
    public static final String COLOR_TRANSPARENT = "color_transparent";

    public static final String CORE_BACKGROUND = "core background";

    public static final String CORE_STROKE = "core stroke";

    public static final String CORE_TEXT = "core text";

    public static final String LEVEL_CONTAINER_BACKGROUND = "level container background";

    public static final String LEVEL_CONTAINER_STROKE = "level container stroke";

    public static final String LEVEL_CONTAINER_TEXT = "level container text";

    public static final String LEVEL_1_BACKGROUND = "level 1 background";

    public static final String LEVEL_1_STROKE = "level 1 stroke";

    public static final String LEVEL_1_TEXT = "level 1 text";

    public static final String LEVEL_2_BACKGROUND = "level 2 background";

    public static final String LEVEL_2_STROKE = "level 2 stroke";

    public static final String LEVEL_2_TEXT = "level 2 text";

    public static final String LEVEL_3_BACKGROUND = "level 3 background";

    public static final String LEVEL_3_STROKE = "level 3 stroke";

    public static final String LEVEL_3_TEXT = "level 3 text";

    public static final String LEVEL_4_BACKGROUND = "level 4 background";

    public static final String LEVEL_4_STROKE = "level 4 stroke";

    public static final String LEVEL_4_TEXT = "level 4 text";

    public static final String LINK_LIGHT = "link light";

    public static final String LINK_DARK = "link dark";

    /** Indexed by inheritance depth, starting with Core at level 0. */
    public static final List<EntityColors> ENTITY_COLORS = List.of(
            new EntityColors(CORE_BACKGROUND, CORE_STROKE, CORE_TEXT),
            new EntityColors(LEVEL_1_BACKGROUND, LEVEL_1_STROKE, LEVEL_1_TEXT),
            new EntityColors(LEVEL_2_BACKGROUND, LEVEL_2_STROKE, LEVEL_2_TEXT),
            new EntityColors(LEVEL_3_BACKGROUND, LEVEL_3_STROKE, LEVEL_3_TEXT),
            new EntityColors(LEVEL_4_BACKGROUND, LEVEL_4_STROKE, LEVEL_4_TEXT));

    static final String BLUE_ITALIC_TEXT_STYLE_NAME = "blue italic";

    static final String ENTITY_LEVEL_TEXT_STYLE_NAME = "entity level";

    static final String NORMAL_TEXT_STYLE_NAME = "normal";

    private static final String AQL_TRUE = "aql:true";

    private final Map<String, String> colorValues = this.createColors();

    public List<ColorPalette> createColorPalettes() {
        var palettes = new ArrayList<>(new DefaultColorPalettesProvider().getDefaultColorPalettes());

        var ontologyPalette = new ViewBuilders().newColorPalette()
                .name("Ontology Color Palette")
                .build();
        this.colorValues.forEach((name, value) -> ontologyPalette.getColors().add(this.fixedColor(name, value)));
        palettes.add(ontologyPalette);

        return palettes;
    }

    public String getEntityTextColor(int level) {
        var colors = ENTITY_COLORS.get(Math.min(level, ENTITY_COLORS.size() - 1));
        return this.colorValues.get(colors.text());
    }

    private Map<String, String> createColors() {
        var colors = new LinkedHashMap<String, String>();
        colors.put(COLOR_TRANSPARENT, "transparent");
        colors.put(CORE_BACKGROUND, "#F8FAFC");
        colors.put(CORE_STROKE, "#163B45");
        colors.put(CORE_TEXT, "#163B45");
        colors.put(LEVEL_CONTAINER_BACKGROUND, "#F8FAFC");
        colors.put(LEVEL_CONTAINER_STROKE, "#DAE0E4");
        colors.put(LEVEL_CONTAINER_TEXT, "#7A858C");
        colors.put(LEVEL_1_BACKGROUND, "#D9EDE8");
        colors.put(LEVEL_1_STROKE, "#347D72");
        colors.put(LEVEL_1_TEXT, "#347D72");
        colors.put(LEVEL_2_BACKGROUND, "#E0EBF6");
        colors.put(LEVEL_2_STROKE, "#507DA8");
        colors.put(LEVEL_2_TEXT, "#507DA8");
        colors.put(LEVEL_3_BACKGROUND, "#EAE4F5");
        colors.put(LEVEL_3_STROKE, "#8063A6");
        colors.put(LEVEL_3_TEXT, "#8063A6");
        colors.put(LEVEL_4_BACKGROUND, "#F6E8D3");
        colors.put(LEVEL_4_STROKE, "#AA7837");
        colors.put(LEVEL_4_TEXT, "#AA7837");
        colors.put(LINK_LIGHT, "#9EA9B1");
        colors.put(LINK_DARK, "#65747E");
        return colors;
    }

    public TextStylePalette createTextStylePalette() {
        return new ViewBuilders()
                .newTextStylePalette()
                .name("Ontology Text Style Palette")
                .styles(this.getEntityLevelStyle(), this.getBlueItalicStyle(), this.getNormalStyle())
                .build();
    }

    private TextStyleDescription getBlueItalicStyle() {
        return new ViewBuilders().newTextStyleDescription()
                .name(BLUE_ITALIC_TEXT_STYLE_NAME)
                .foregroundColorExpression("aql:'#6584e2'")
                .isItalicExpression(AQL_TRUE)
                .build();
    }

    private TextStyleDescription getEntityLevelStyle() {
        return new ViewBuilders().newTextStyleDescription()
                .name(ENTITY_LEVEL_TEXT_STYLE_NAME)
                .foregroundColorExpression("aql:self.getEntityLabelPrefixColor()")
                .isBoldExpression(AQL_TRUE)
                .build();
    }

    private TextStyleDescription getNormalStyle() {
        return new ViewBuilders().newTextStyleDescription()
                .name(NORMAL_TEXT_STYLE_NAME)
                .build();
    }

    private FixedColor fixedColor(String name, String value) {
        return new ViewBuilders().newFixedColor()
                .name(name)
                .value(value)
                .build();
    }
}
