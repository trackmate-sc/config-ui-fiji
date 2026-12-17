/*-
 * #%L
 * A Java library to facilitate building user-interfaces for
 * 		simple Fiji plugins.
 * %%
 * Copyright (C) 2026 Institut Pasteur
 * %%
 * Redistribution and use in source and binary forms, with or without modification,
 * are permitted provided that the following conditions are met:
 * 
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 * 
 * 3. Neither the name of the Institut Pasteur nor the names of its contributors
 *    may be used to endorse or promote products derived from this software without
 *    specific prior written permission.
 * 
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE DISCLAIMED.
 * IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE FOR ANY DIRECT,
 * INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING,
 * BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES; LOSS OF USE,
 * DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF
 * LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE
 * OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED
 * OF THE POSSIBILITY OF SUCH DAMAGE.
 * #L%
 */
package org.scijava.ui.config.fiji;

import java.awt.Rectangle;

import ij.ImagePlus;
import ij.gui.Roi;
import ij.measure.Calibration;
import net.imagej.ImgPlus;
import net.imagej.ImgPlusMetadata;
import net.imagej.axis.Axes;
import net.imagej.axis.AxisType;
import net.imagej.axis.CalibratedAxis;
import net.imagej.axis.DefaultAxisType;
import net.imagej.axis.DefaultLinearAxis;
import net.imglib2.FinalInterval;
import net.imglib2.RandomAccessibleInterval;
import net.imglib2.appose.utils.AxisInfo;
import net.imglib2.img.ImagePlusAdapter;
import net.imglib2.img.Img;
import net.imglib2.img.ImgView;
import net.imglib2.type.NativeType;
import net.imglib2.type.numeric.RealType;
import net.imglib2.type.numeric.real.DoubleType;
import net.imglib2.view.Views;

public class ApposeUtils
{

	private static final AxisType UNKNOWN_AXIS = new DefaultAxisType( "Unknown" );

	/**
	 * Wraps a RandomAccessibleInterval in a calibrated {@link ImgPlus}: the
	 * axis types are derived from the specified {@link AxisInfo} (X, Y, C, Z
	 * and T for the axes they describe, unknown for the others), and the scale
	 * and unit of each axis are taken from the original image.
	 *
	 * @param <R>
	 *            the type of the image.
	 * @param rai
	 *            the image to wrap.
	 * @param axisInfo
	 *            the axes of the image.
	 * @param original
	 *            the original image, used for the calibration of the axes.
	 * @return a new ImgPlus wrapping the image.
	 * @throws IllegalArgumentException
	 *             if the image has an axis the original image does not have.
	 */
	public static < R extends RealType< R > & NativeType< R > > ImgPlus< R > toImgPlus(
			final RandomAccessibleInterval< R > rai,
			final AxisInfo axisInfo,
			final ImgPlusMetadata original )
	{
		final AxisType[] types = new AxisType[ rai.numDimensions() ];
		for ( int d = 0; d < types.length; d++ )
			types[ d ] = axisType( axisInfo.axis( d ) );

		for ( final AxisType type : types )
			if ( original.dimensionIndex( type ) < 0 )
				throw new IllegalArgumentException( "The original image has no " + type.getLabel() + " axis, but the image does." );

		final CalibratedAxis[] axes = new CalibratedAxis[ rai.numDimensions() ];
		for ( int d = 0; d < axes.length; d++ )
		{
			final int od = original.dimensionIndex( types[ d ] );
			if ( od < 0 )
				axes[ d ] = new DefaultLinearAxis( types[ d ] );
			else
				axes[ d ] = new DefaultLinearAxis( types[ d ], original.axis( od ).unit(), original.averageScale( od ) );
		}
		final Img< R > img = ImgView.wrap( rai );
		return new ImgPlus<>( img, "image", axes );
	}

	/**
	 * Maps the name of an axis as returned by {@link AxisInfo#axis(int)} to
	 * the corresponding imagej axis type. Unknown or missing axis names map to
	 * an unknown axis type.
	 *
	 * @param axis
	 *            the axis name, one of "X", "Y", "C", "Z" or "T", or null.
	 * @return the corresponding axis type.
	 */
	private static AxisType axisType( final String axis )
	{
		if ( axis == null )
			return UNKNOWN_AXIS;
		switch ( axis )
		{
			case "X":
				return Axes.X;
			case "Y":
				return Axes.Y;
			case "C":
				return Axes.CHANNEL;
			case "Z":
				return Axes.Z;
			case "T":
				return Axes.TIME;
			default:
				return UNKNOWN_AXIS;
		}
	}

	/**
	 * Copies the calibration of an ImgPlus to an ImagePlus: the scale and the
	 * unit of each ImgPlus axis map to the corresponding fields of the
	 * ImagePlus calibration (pixelWidth, pixelHeight, pixelDepth,
	 * frameInterval).
	 *
	 * @param src
	 *            the image to copy the calibration from.
	 * @param target
	 *            the image to copy the calibration to.
	 */
	public static void copyCalibration( final ImgPlus< ? > src, final ImagePlus target )
	{
		target.setCalibration( calibration( src ) );
	}

	/**
	 * Builds an ImageJ1 {@link Calibration} from the axes of an ImgPlus: the
	 * scale of each ImgPlus axis maps to the corresponding calibration field
	 * (pixelWidth, pixelHeight, pixelDepth, frameInterval), and so do the
	 * units.
	 *
	 * @param img
	 *            the image to build the calibration from.
	 * @return a new Calibration.
	 */
	public static Calibration calibration( final ImgPlus< ? > img )
	{
		final Calibration cal = new Calibration();
		for ( int d = 0; d < img.numDimensions(); d++ )
		{
			final AxisType type = img.axis( d ).type();
			final double spacing = img.averageScale( d );
			final String unit = img.axis( d ).unit();
			if ( type == Axes.X )
			{
				cal.pixelWidth = spacing;
				cal.setXUnit( unit );
			}
			else if ( type == Axes.Y )
			{
				cal.pixelHeight = spacing;
				cal.setYUnit( unit );
			}
			else if ( type == Axes.Z )
			{
				cal.pixelDepth = spacing;
				cal.setZUnit( unit );
			}
			else if ( type == Axes.TIME )
			{
				cal.frameInterval = spacing;
				cal.setTimeUnit( unit );
			}
		}
		return cal;
	}

	/**
	 * Creates an AxisInfo object for the axes of the input image.
	 * <p>
	 * Only work for X, Y, C, Z and T axes.
	 *
	 * @param img
	 *            the input image
	 * @return the AxisInfo of the input image.
	 */
	public static AxisInfo getAxisInfo( final ImgPlus< ? > img )
	{
		final int x = img.dimensionIndex( Axes.X );
		final int y = img.dimensionIndex( Axes.Y );
		final int c = img.dimensionIndex( Axes.CHANNEL );
		final int z = img.dimensionIndex( Axes.Z );
		final int t = img.dimensionIndex( Axes.TIME );
		return new AxisInfo( x, y, c, z, t );
	}

	/**
	 * A utility to wrap an ImagePlus into an ImgPlus, without too many
	 * warnings.
	 * <p>
	 * If the input ImagePlus has a ROI, the returned ImgPlus will be a view of
	 * the original image, restricted to the bounding box of the ROI in X and Y
	 * (and with min for X and Y set to the min and max of the ROI bounding
	 * box). If the input ImagePlus does not have a ROI, the returned ImgPlus
	 * wrap the full image.
	 */
	@SuppressWarnings( { "rawtypes", "unchecked" } )
	public static final < T > ImgPlus< T > rawWraps( final ImagePlus imp )
	{
		final Roi roi = imp.getRoi();
		final ImgPlus< DoubleType > img = ImagePlusAdapter.wrapImgPlus( imp );
		final ImgPlus raw = img;
		if ( roi == null )
			return raw;

		// Crop the view to the bounding box of the ROI.
		final Rectangle bounds = roi.getBounds();
		final long min[] = img.minAsLongArray();
		final long max[] = img.maxAsLongArray();
		min[ 0 ] = bounds.x;
		min[ 1 ] = bounds.y;
		max[ 0 ] = bounds.x + bounds.width - 1;
		max[ 1 ] = bounds.y + bounds.height - 1;
		final FinalInterval interval = new FinalInterval( min, max );
		final RandomAccessibleInterval view = Views.interval( raw, interval );

		final Img img2 = ImgView.wrap( view, img.factory() );
		final ImgPlus raw2 = new ImgPlus( img2, raw );
		return raw2;
	}
}
