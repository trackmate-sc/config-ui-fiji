package org.scijava.ui.config.fiji.listeners;

import java.util.function.Consumer;

import org.apposed.appose.BuildListener;
import org.apposed.appose.TaskEvent;

import ij.IJ;

public class FijiApposeListeners
{

	private static abstract class BasicBuildListener implements BuildListener, Consumer< TaskEvent >
	{

		protected abstract void log( String msg );

		protected abstract void error( String msg );

		protected abstract void progress( double d );

		protected void log( final String envName, final String text )
		{
			log( "[" + envName + "] " + text );
		}

		@Override
		public void buildError( final String envName, final String text )
		{
			log( envName, text );
		}

		@Override
		public void buildFinished( final String envName, final Throwable throwable )
		{
			if ( throwable == null )
				log( envName, "Build finished" );
			else
			{
				error( "[" + envName + "] Build finished with error: " + throwable.getMessage() );
				throwable.printStackTrace();
			}
		}

		@Override
		public void buildOutput( final String envName, final String text )
		{
			log( envName, text );
		}

		@Override
		public void buildProgress( final String envName, final String title, final long current, final long maximum )
		{
			log( envName, title );
			progress( ( double ) current / maximum );
		}

		@Override
		public void accept( final TaskEvent event )
		{
			if ( event.message != null && !event.message.isEmpty() )
				log( event.responseType + " - " + event.message );
			if ( event.maximum > 0 )
				progress( ( double ) event.current / event.maximum );
		}
	}

	private static final BasicBuildListener FIJI_STATUS_LISTENER = new BasicBuildListener()
	{

		@Override
		protected void log( final String msg )
		{
			IJ.showStatus( msg );
		}

		@Override
		protected void error( final String msg )
		{
			IJ.error( "Appose", msg );
		}

		@Override
		protected void progress( final double d )
		{
			IJ.showProgress( d );
		}
	};

	public static final BuildListener BUILD_LISTENER = FIJI_STATUS_LISTENER;

	public static final Consumer< TaskEvent > TASK_LISTENER = FIJI_STATUS_LISTENER;

}
