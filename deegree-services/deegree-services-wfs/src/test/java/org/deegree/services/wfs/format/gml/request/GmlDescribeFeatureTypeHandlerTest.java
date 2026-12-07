/*----------------------------------------------------------------------------
 This file is part of deegree, http://deegree.org/
 Copyright (C) 2001-2026 by:
 - Department of Geography, University of Bonn -
 and
 - lat/lon GmbH -

 This library is free software; you can redistribute it and/or modify it under
 the terms of the GNU Lesser General Public License as published by the Free
 Software Foundation; either version 2.1 of the License, or (at your option)
 any later version.
 This library is distributed in the hope that it will be useful, but WITHOUT
 ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS
 FOR A PARTICULAR PURPOSE. See the GNU Lesser General Public License for more
 details.
 You should have received a copy of the GNU Lesser General Public License
 along with this library; if not, write to the Free Software Foundation, Inc.,
 59 Temple Place, Suite 330, Boston, MA 02111-1307 USA

 Contact information:

 lat/lon GmbH
 Aennchenstr. 19, 53177 Bonn
 Germany
 http://lat-lon.de/

 Department of Geography, University of Bonn
 Prof. Dr. Klaus Greve
 Postfach 1147, 53001 Bonn
 Germany
 http://www.geographie.uni-bonn.de/deegree/

 e-mail: info@deegree.org
 ----------------------------------------------------------------------------*/
package org.deegree.services.wfs.format.gml.request;

import static java.util.Arrays.asList;
import static java.util.Collections.emptyList;
import static java.util.Collections.singletonList;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.StringWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import javax.xml.namespace.QName;
import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamWriter;

import org.deegree.commons.tom.gml.property.PropertyType;
import org.deegree.feature.persistence.FeatureStore;
import org.deegree.feature.types.AppSchema;
import org.deegree.feature.types.FeatureType;
import org.deegree.feature.types.property.FeaturePropertyType;
import org.deegree.gml.GMLVersion;
import org.deegree.gml.schema.GMLAppSchemaWriter;
import org.deegree.protocol.wfs.describefeaturetype.DescribeFeatureType;
import org.deegree.services.wfs.WfsFeatureStoreManager;
import org.junit.Test;

/**
 * Tests for {@link GmlDescribeFeatureTypeHandler}, especially the selection of the
 * feature types exported into a DescribeFeatureType response.
 *
 * @author <a href="mailto:tnalbant@users.noreply.github.com">Turgay Nalbant</a>
 */
public class GmlDescribeFeatureTypeHandlerTest {

	private static final String APP_NS = "https://example.com/app";

	private static final String OTHER_NS = "https://example.com/other";

	/**
	 * A DescribeFeatureType request for a single feature type must not export unrelated
	 * feature types that share its namespace.
	 */
	@Test
	public void requestedFeatureTypeIsExportedWithoutUnrelatedFeatureTypes() {
		FeatureType featureA = createFeatureType(APP_NS, "FeatureA");
		FeatureType featureB = createFeatureType(APP_NS, "FeatureB");
		FeatureType featureC = createFeatureType(APP_NS, "FeatureC");
		WfsFeatureStoreManager storeManager = createStoreManager(featureA, featureB, featureC);

		List<FeatureType> exported = GmlDescribeFeatureTypeHandler
			.getFeatureTypesToExport(createRequest(new QName(APP_NS, "FeatureB")), APP_NS, storeManager);

		assertEquals(singletonList(featureB), exported);
	}

	/**
	 * A feature type referenced by a feature typed property has to be exported as well,
	 * otherwise the generated schema references an undeclared element.
	 */
	@Test
	public void referencedFeatureTypeIsExportedAsDependency() {
		FeatureType featureA = createFeatureType(APP_NS, "FeatureA");
		FeatureType featureB = createFeatureType(APP_NS, "FeatureB");
		FeatureType featureC = createFeatureType(APP_NS, "FeatureC");
		FeaturePropertyType propertyType = mock(FeaturePropertyType.class);
		when(propertyType.getFTName()).thenReturn(new QName(APP_NS, "FeatureA"));
		when(featureB.getPropertyDeclarations()).thenReturn(singletonList((PropertyType) propertyType));
		WfsFeatureStoreManager storeManager = createStoreManager(featureA, featureB, featureC);

		List<FeatureType> exported = GmlDescribeFeatureTypeHandler
			.getFeatureTypesToExport(createRequest(new QName(APP_NS, "FeatureB")), APP_NS, storeManager);

		assertEquals(asList(featureB, featureA), exported);
	}

	/**
	 * An abstract super type has to be exported as well, otherwise the substitution group
	 * of the requested feature type is not resolvable.
	 */
	@Test
	public void superTypeIsExportedAsDependency() {
		FeatureType abstractFeature = createFeatureType(APP_NS, "AbstractFeature");
		FeatureType featureB = createFeatureType(APP_NS, "FeatureB");
		FeatureType featureC = createFeatureType(APP_NS, "FeatureC");
		AppSchema schema = mock(AppSchema.class);
		when(schema.getParent(featureB)).thenReturn(abstractFeature);
		when(schema.getDirectSubtypes(any(FeatureType.class))).thenReturn(new FeatureType[0]);
		when(featureB.getSchema()).thenReturn(schema);
		when(featureC.getSchema()).thenReturn(schema);
		WfsFeatureStoreManager storeManager = createStoreManager(featureB, featureC);

		List<FeatureType> exported = GmlDescribeFeatureTypeHandler
			.getFeatureTypesToExport(createRequest(new QName(APP_NS, "FeatureB")), APP_NS, storeManager);

		assertEquals(asList(featureB, abstractFeature), exported);
	}

	/**
	 * A DescribeFeatureType request without type names still has to describe the complete
	 * schema.
	 */
	@Test
	public void allFeatureTypesAreExportedWithoutRequestedFeatureTypes() {
		FeatureType featureA = createFeatureType(APP_NS, "FeatureA");
		FeatureType featureB = createFeatureType(APP_NS, "FeatureB");
		FeatureType featureC = createFeatureType(APP_NS, "FeatureC");
		WfsFeatureStoreManager storeManager = createStoreManager(featureA, featureB, featureC);

		List<FeatureType> exported = GmlDescribeFeatureTypeHandler.getFeatureTypesToExport(createRequest(), APP_NS,
				storeManager);

		assertEquals(asList(featureA, featureB, featureC), exported);
	}

	/**
	 * Feature types of another namespace are imported, not embedded into the response
	 * document.
	 */
	@Test
	public void requestedFeatureTypeOfOtherNamespaceIsNotExported() {
		FeatureType featureB = createFeatureType(APP_NS, "FeatureB");
		FeatureType otherFeature = createFeatureType(OTHER_NS, "OtherFeature");
		WfsFeatureStoreManager storeManager = createStoreManager(featureB, otherFeature);

		List<FeatureType> exported = GmlDescribeFeatureTypeHandler.getFeatureTypesToExport(
				createRequest(new QName(APP_NS, "FeatureB"), new QName(OTHER_NS, "OtherFeature")), APP_NS,
				storeManager);

		assertEquals(singletonList(featureB), exported);
	}

	/**
	 * The generated schema document contains the declaration of the requested feature
	 * type only.
	 */
	@Test
	public void schemaDocumentContainsOnlyTheRequestedFeatureTypeDeclaration() throws Exception {
		FeatureType featureA = createFeatureType(APP_NS, "FeatureA");
		FeatureType featureB = createFeatureType(APP_NS, "FeatureB");
		FeatureType featureC = createFeatureType(APP_NS, "FeatureC");
		WfsFeatureStoreManager storeManager = createStoreManager(featureA, featureB, featureC);

		List<FeatureType> exported = GmlDescribeFeatureTypeHandler
			.getFeatureTypesToExport(createRequest(new QName(APP_NS, "FeatureB")), APP_NS, storeManager);
		String schemaDocument = writeSchemaDocument(exported);

		assertTrue(schemaDocument, schemaDocument.contains("name=\"FeatureB\""));
		assertFalse(schemaDocument, schemaDocument.contains("name=\"FeatureA\""));
		assertFalse(schemaDocument, schemaDocument.contains("name=\"FeatureC\""));
	}

	private static String writeSchemaDocument(List<FeatureType> featureTypes) throws XMLStreamException {
		GMLAppSchemaWriter exporter = new GMLAppSchemaWriter(GMLVersion.GML_32, APP_NS, new HashMap<String, String>(),
				new HashMap<String, String>());
		StringWriter out = new StringWriter();
		XMLStreamWriter writer = XMLOutputFactory.newFactory().createXMLStreamWriter(out);
		exporter.export(writer, featureTypes);
		writer.flush();
		return out.toString();
	}

	private static DescribeFeatureType createRequest(QName... typeNames) {
		DescribeFeatureType request = mock(DescribeFeatureType.class);
		when(request.getTypeNames()).thenReturn(typeNames.length == 0 ? null : typeNames);
		return request;
	}

	private static WfsFeatureStoreManager createStoreManager(FeatureType... featureTypes) {
		FeatureStore store = mock(FeatureStore.class);
		AppSchema schema = mock(AppSchema.class);
		when(store.getSchema()).thenReturn(schema);
		when(schema.getFeatureTypes(APP_NS, true, true)).thenReturn(new ArrayList<FeatureType>(asList(featureTypes)));
		WfsFeatureStoreManager storeManager = mock(WfsFeatureStoreManager.class);
		when(storeManager.getStores()).thenReturn(new FeatureStore[] { store });
		for (FeatureType featureType : featureTypes) {
			when(storeManager.lookupFeatureType(featureType.getName())).thenReturn(featureType);
		}
		return storeManager;
	}

	private static FeatureType createFeatureType(String namespace, String localName) {
		AppSchema schema = mock(AppSchema.class);
		when(schema.getDirectSubtypes(any(FeatureType.class))).thenReturn(new FeatureType[0]);
		FeatureType featureType = mock(FeatureType.class);
		when(featureType.getName()).thenReturn(new QName(namespace, localName));
		when(featureType.getSchema()).thenReturn(schema);
		when(featureType.getPropertyDeclarations()).thenReturn(emptyList());
		return featureType;
	}

}
