/*----------------------------------------------------------------------------
 This file is part of deegree
 Copyright (C) 2001-2026 by:
 - Department of Geography, University of Bonn -
 and
 - grit graphische Informationstechnik Beratungsgesellschaft mbH -
 and others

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

 e-mail: info@deegree.org

 website: https://www.deegree.org/
----------------------------------------------------------------------------*/
package org.deegree.geometry.io;

import org.deegree.geometry.Geometry;
import org.deegree.geometry.io.ewkb.Axis;
import org.deegree.geometry.io.ewkb.BinaryParser;
import org.deegree.geometry.primitive.Point;
import org.junit.Test;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * EWKB Tests without dependencies
 *
 * <br/>
 * <b>NOTE:</b> More tests are in module deegree-core-unit-tests to prevent circular
 * dependencies
 */
public class EWKBTests {

	private final String POINT_EXTENDED_WKB = "01010000000000000000805b400000000000001440";

	@Test
	public void testExtendedWKBtoGeometry() {
		Geometry parsedGeom = BinaryParser.parse(Axis.AUTO, BinaryParser.SRID_TO_NONE, POINT_EXTENDED_WKB);
		assertNotNull("EWKB -> Geom (Geometry)", parsedGeom);
		assertTrue("EWKB is Point", parsedGeom instanceof Point);
	}

}
