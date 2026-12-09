<?xml version="1.0" encoding="utf-8"?>
<xsl:stylesheet version="1.1" xmlns:xsl="http://www.w3.org/1999/XSL/Transform" 
xmlns:fo="http://www.w3.org/1999/XSL/Format" exclude-result-prefixes="fo">	

<xsl:import href="page-layouts.xsl" />
<xsl:import href="compactibility-info-template.xsl"/>
<xsl:import href="compactibility-chart-template.xsl"/>
<xsl:import href="kuta-template.xsl"/>
<xsl:import href="dosha-template.xsl"/>
<xsl:import href="info-template.xsl"/>
<xsl:import href="chart-template.xsl"/>
<xsl:import href="header-footer-template.xsl" />
<xsl:import href="table-header-row-template.xsl" />
<xsl:import href="table-row-template.xsl" />


	<xsl:output method="xml" version="1.0" omit-xml-declaration="no" indent="yes"/>
	
	<xsl:template match="Compatibility | Compactibility">

		<fo:root xmlns:fo="http://www.w3.org/1999/XSL/Format" font-family="sans-serif">

			<xsl:call-template name="page-layouts" />
			
			<fo:page-sequence master-reference="SimplePage">
			
				<xsl:call-template name="header-footer" />

				<fo:flow flow-name="xsl-region-body">
					
					<fo:block>
					
							
							<fo:table width="490pt" table-layout="fixed" >
								<fo:table-column column-width="245pt"/>
								<fo:table-column column-width="245pt"/>
								<fo:table-body> <fo:table-row> <fo:table-cell padding-top="5pt" padding-after="5pt">
									<fo:block text-align="center">
							
											<xsl:apply-templates select="Boy/Horoscope-Information"  > 
												<xsl:with-param name="title"  select="'Boy'"/>
											</xsl:apply-templates>
											
									</fo:block>
								</fo:table-cell>
								<fo:table-cell padding-top="5" padding-after="5">
									<fo:block text-align="center">
									
											<xsl:apply-templates select="Girl/Horoscope-Information"  > 
												<xsl:with-param name="title"  select="'Girl'"/>
											</xsl:apply-templates>
											
									</fo:block>
								</fo:table-cell>
								</fo:table-row></fo:table-body>
							</fo:table>
							
							<xsl:apply-templates select="Kuta-Analysis" /> 
							
					</fo:block>
					
				</fo:flow>

			</fo:page-sequence>
			
			<xsl:if test="@hasHoroscope = 'true'" >
			
				<fo:page-sequence master-reference="SimplePage">
				
					<xsl:call-template name="header-footer" />
	
					<fo:flow flow-name="xsl-region-body">
						
						<fo:block >
							
							<xsl:call-template name="compactibility-chart-template" />
	
						</fo:block>
	
					</fo:flow>
	
				</fo:page-sequence>
				
				<fo:page-sequence master-reference="SimplePage">
				
					<xsl:call-template name="header-footer" />
	
					<fo:flow flow-name="xsl-region-body">
						
						<fo:block >
							
							<xsl:apply-templates select="Dosha-Analysis" /> 
	
						</fo:block>
	
					</fo:flow>
	
				</fo:page-sequence>
						
			</xsl:if>

			<xsl:if test="Note-Line">
				<fo:page-sequence master-reference="SimplePage">
					<xsl:call-template name="header-footer" />
					<fo:flow flow-name="xsl-region-body">
						<fo:table width="490pt" margin-top="40pt" table-layout="fixed" keep-with-next.within-page="always">
							<fo:table-column column-width="490pt"/>
							<fo:table-body>
								<fo:table-row>
									<fo:table-cell padding-top="5pt" padding-after="5pt">
										<fo:block text-align="center">
											Notes
										</fo:block>
									</fo:table-cell>
								</fo:table-row>
							</fo:table-body>
						</fo:table>

						<fo:table width="490pt" margin-top="10pt" table-layout="fixed">
							<fo:table-column column-width="490pt"/>
							<fo:table-body>
								<fo:table-row>
									<fo:table-cell padding-left="20pt" padding-top="5pt" padding-after="5pt">
										<fo:block font-size="10pt" line-height="15pt">
											<xsl:for-each select="Note-Line">
												<fo:block space-after="6pt">
													<xsl:value-of select="." />
												</fo:block>
											</xsl:for-each>
										</fo:block>
									</fo:table-cell>
								</fo:table-row>
							</fo:table-body>
						</fo:table>
					</fo:flow>
				</fo:page-sequence>
			</xsl:if>

		</fo:root>
	</xsl:template>
 
</xsl:stylesheet>