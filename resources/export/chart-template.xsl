<?xml version='1.0'?>
<xsl:stylesheet version="1.1" xmlns:xsl="http://www.w3.org/1999/XSL/Transform" 
xmlns:fo="http://www.w3.org/1999/XSL/Format"  exclude-result-prefixes="fo">	


	<!-- ******************************************************************** -->
	<!-- Template for drawing chart starts -->
	<!-- ******************************************************************** -->

	<xsl:template match="Chart">
	
		<fo:table width="224pt" border-separation="1pt" table-layout="fixed" keep-together.within-column="always">
			<fo:table-column column-width="56pt"/>
			<fo:table-column column-width="56pt"/>
			<fo:table-column column-width="56pt"/>
			<fo:table-column column-width="56pt"/>

			<fo:table-body >

				<fo:table-row> 
					<xsl:apply-templates select="House[@No = 12]" />
					<xsl:apply-templates select="House[@No = 1]" />
					<xsl:apply-templates select="House[@No = 2]" />
					<xsl:apply-templates select="House[@No = 3]" />
				</fo:table-row>

				<fo:table-row> 
					<xsl:apply-templates select="House[@No = 11]" />

					<fo:table-cell number-columns-spanned="2" number-rows-spanned="2" > 
						<fo:block padding-top="40pt" text-align="center" font-size="9.5pt" font-family="sans-serif" font-weight="700"> 
							<xsl:value-of select="@Name" /> 
						</fo:block> 
					</fo:table-cell>
					
					<xsl:apply-templates select="House[@No = 4]" />
				</fo:table-row>

				<fo:table-row> 
					<xsl:apply-templates select="House[@No = 10]" />
					
					<xsl:apply-templates select="House[@No = 5]" />
				</fo:table-row>

				<fo:table-row> 
					<xsl:apply-templates select="House[@No = 9]" />
					<xsl:apply-templates select="House[@No = 8]" />
					<xsl:apply-templates select="House[@No = 7]" />
					<xsl:apply-templates select="House[@No = 6]" />
				</fo:table-row>

		    </fo:table-body>
	    </fo:table>
	</xsl:template>	

	

	<!-- ******************************************************************** -->
	<!-- Template for drawing house in chart begins -->
	<!-- ******************************************************************** -->

    <xsl:template match="House" >
	<fo:table-cell  border-width="0.3pt" border-style="solid" height="48pt" width="56pt" >

		<fo:table width="55pt" table-layout="fixed">
			<fo:table-column column-width="18pt"/>
			<fo:table-column column-width="19pt"/>
			<fo:table-column column-width="18pt"/>
			<fo:table-body>
		
			<xsl:choose>

				<xsl:when test="count(Planet) = 0">
					<fo:table-row>
						<fo:table-cell number-columns-spanned="3"><fo:block/></fo:table-cell>
					</fo:table-row>
				</xsl:when>

				<xsl:when test="count(Planet) = 1">

					<fo:table-row> 
						<fo:table-cell padding-top="11pt" number-columns-spanned="3" > 
							<fo:block /> 
						</fo:table-cell>
					</fo:table-row>

					<fo:table-row> 
						<fo:table-cell padding-top="5pt"> <fo:block /> </fo:table-cell>
							<xsl:apply-templates select="Planet[1]" />	
						<fo:table-cell padding-top="5pt"> <fo:block /> </fo:table-cell>
					</fo:table-row>
				
					<fo:table-row> 
						<fo:table-cell padding-top="5pt" number-columns-spanned="3" > 
							<fo:block /> 
						</fo:table-cell>
					</fo:table-row>

				</xsl:when>

				<xsl:when test="count(Planet) = 2">

					<fo:table-row> 
						<xsl:apply-templates select="Planet[1]" />
						<fo:table-cell padding-top="5pt" number-columns-spanned="2"> <fo:block /> </fo:table-cell>
					</fo:table-row>

					<fo:table-row> 
						<fo:table-cell padding-top="11pt" number-columns-spanned="3" > 
							<fo:block /> 
						</fo:table-cell>
					</fo:table-row>

					<fo:table-row> 
						<fo:table-cell padding-top="5pt" number-columns-spanned="2"> <fo:block /> </fo:table-cell>
						<xsl:apply-templates select="Planet[2]" />
					</fo:table-row>

				</xsl:when>

				<xsl:when test="count(Planet) = 3">

					<fo:table-row> 
						<fo:table-cell padding-top="5pt"> <fo:block /> </fo:table-cell>
							<xsl:apply-templates select="Planet[1]" />	
						<fo:table-cell padding-top="5pt"> <fo:block /> </fo:table-cell>
					</fo:table-row>

					<fo:table-row> 
						<fo:table-cell padding-top="11pt" number-columns-spanned="3" > 
							<fo:block /> 
						</fo:table-cell>
					</fo:table-row>

					<fo:table-row> 
						<xsl:apply-templates select="Planet[2]" />	
						<fo:table-cell padding-top="5pt"> <fo:block /> </fo:table-cell>
						<xsl:apply-templates select="Planet[3]" />		
					</fo:table-row>

				</xsl:when>

				<xsl:when test="count(Planet) = 4">

					<fo:table-row> 
						<xsl:apply-templates select="Planet[1]" />	
						<fo:table-cell padding-top="5pt"> <fo:block /> </fo:table-cell>
						<xsl:apply-templates select="Planet[2]" />		
					</fo:table-row>

					<fo:table-row> 
						<fo:table-cell padding-top="11pt" number-columns-spanned="3" > 
							<fo:block /> 
						</fo:table-cell>
					</fo:table-row>

					<fo:table-row> 
						<xsl:apply-templates select="Planet[3]" />	
						<fo:table-cell padding-top="5pt"> <fo:block /> </fo:table-cell>
						<xsl:apply-templates select="Planet[4]" />		
					</fo:table-row>

				</xsl:when>

				<xsl:when test="count(Planet) = 5">

					<fo:table-row> 
						<xsl:apply-templates select="Planet[1]" />	
						<fo:table-cell padding-top="5pt"> <fo:block /> </fo:table-cell>
						<xsl:apply-templates select="Planet[2]" />		
					</fo:table-row>

					<fo:table-row> 
						<fo:table-cell padding-top="5pt"> <fo:block /> </fo:table-cell>
							<xsl:apply-templates select="Planet[5]" />	
						<fo:table-cell padding-top="5pt"> <fo:block /> </fo:table-cell>
					</fo:table-row>

					<fo:table-row> 
						<xsl:apply-templates select="Planet[3]" />	
						<fo:table-cell padding-top="5pt"> <fo:block /> </fo:table-cell>
						<xsl:apply-templates select="Planet[4]" />		
					</fo:table-row>

				</xsl:when>

				<xsl:when test="count(Planet) = 6">

					<fo:table-row> 
						<xsl:apply-templates select="Planet[1]" />	
						<fo:table-cell padding-top="5pt"> <fo:block /> </fo:table-cell>
						<xsl:apply-templates select="Planet[2]" />		
					</fo:table-row>

					<fo:table-row> 
						<xsl:apply-templates select="Planet[5]" />	
						<fo:table-cell padding-top="5pt"> <fo:block /> </fo:table-cell>
						<xsl:apply-templates select="Planet[6]" />		
					</fo:table-row>

					<fo:table-row> 
						<xsl:apply-templates select="Planet[3]" />	
						<fo:table-cell padding-top="5pt"> <fo:block /> </fo:table-cell>
						<xsl:apply-templates select="Planet[4]" />		
					</fo:table-row>

				</xsl:when>

				<xsl:when test="count(Planet) = 7">

					<fo:table-row> 
						<xsl:apply-templates select="Planet[1]" />	
						<fo:table-cell padding-top="5pt"> <fo:block /> </fo:table-cell>
						<xsl:apply-templates select="Planet[2]" />		
					</fo:table-row>

					<fo:table-row> 
						<xsl:apply-templates select="Planet[5]" />	
						<xsl:apply-templates select="Planet[6]" />	
						<xsl:apply-templates select="Planet[7]" />		
					</fo:table-row>

					<fo:table-row> 
						<xsl:apply-templates select="Planet[3]" />	
						<fo:table-cell padding-top="5pt"> <fo:block /> </fo:table-cell>
						<xsl:apply-templates select="Planet[4]" />		
					</fo:table-row>

				</xsl:when>

				<xsl:when test="count(Planet) = 8">

					<fo:table-row> 
						<xsl:apply-templates select="Planet[1]" />	
						<xsl:apply-templates select="Planet[2]" />	
						<xsl:apply-templates select="Planet[3]" />
					</fo:table-row>

					<fo:table-row> 
						<xsl:apply-templates select="Planet[7]" />	
						<fo:table-cell padding-top="5pt"> <fo:block /> </fo:table-cell>
						<xsl:apply-templates select="Planet[8]" />			
					</fo:table-row>

					<fo:table-row> 
						<xsl:apply-templates select="Planet[4]" />	
						<xsl:apply-templates select="Planet[5]" />	
						<xsl:apply-templates select="Planet[6]" />	
					</fo:table-row>

				</xsl:when>

				<xsl:when test="count(Planet) = 9">

					<fo:table-row>
						<xsl:apply-templates select="Planet[1]" />
						<xsl:apply-templates select="Planet[2]" />
						<xsl:apply-templates select="Planet[3]" />
					</fo:table-row>

					<fo:table-row>
						<xsl:apply-templates select="Planet[4]" />
						<xsl:apply-templates select="Planet[5]" />
						<xsl:apply-templates select="Planet[6]" />
					</fo:table-row>

					<fo:table-row>
						<xsl:apply-templates select="Planet[7]" />
						<xsl:apply-templates select="Planet[8]" />
						<xsl:apply-templates select="Planet[9]" />
					</fo:table-row>

				</xsl:when>

				<xsl:otherwise>

					<xsl:for-each select="Planet[position() mod 3 = 1]">
						<fo:table-row>
							<xsl:apply-templates select="." mode="compact" />
							<xsl:choose>
								<xsl:when test="following-sibling::Planet[1]">
									<xsl:apply-templates select="following-sibling::Planet[1]" mode="compact" />
								</xsl:when>
								<xsl:otherwise>
									<fo:table-cell><fo:block/></fo:table-cell>
								</xsl:otherwise>
							</xsl:choose>
							<xsl:choose>
								<xsl:when test="following-sibling::Planet[2]">
									<xsl:apply-templates select="following-sibling::Planet[2]" mode="compact" />
								</xsl:when>
								<xsl:otherwise>
									<fo:table-cell><fo:block/></fo:table-cell>
								</xsl:otherwise>
							</xsl:choose>
						</fo:table-row>
					</xsl:for-each>

				</xsl:otherwise>

			</xsl:choose>
		
		</fo:table-body> </fo:table>
		
	</fo:table-cell>
	</xsl:template>

	

	<!-- ******************************************************************** -->
	<!-- Template for drawing planet in house begins -->
	<!-- ******************************************************************** -->

	<xsl:template match="Planet" >

		<fo:table-cell padding-top="4pt"  >
		
			<xsl:choose>
				
				<xsl:when test=". ='Asc' ">
				
					<fo:block text-align="center" font-family="Courier" font-size="9pt" font-weight="bold" font-style="italic">
						<xsl:value-of select="." />
					</fo:block>
				
				</xsl:when>
				
				<xsl:when test=". ='Mo' ">
				
					<fo:block text-align="center" font-family="Courier" font-size="9pt"  font-style="italic">
						<xsl:value-of select="." />
					</fo:block>
				
				</xsl:when>
				
				<xsl:otherwise>
				
					<fo:block text-align="center" font-family="sans-serif" font-size="9pt">
						<xsl:value-of select="." />
					</fo:block>
			
				</xsl:otherwise>
			
			</xsl:choose>
			
			
			

		</fo:table-cell>

	</xsl:template>

	<xsl:template match="Planet" mode="compact">
		<fo:table-cell padding-top="1pt">
			<xsl:choose>
				<xsl:when test=". ='Asc' ">
					<fo:block text-align="center" font-family="Courier" font-size="6.5pt" font-weight="bold" font-style="italic">
						<xsl:value-of select="." />
					</fo:block>
				</xsl:when>
				<xsl:when test=". ='Mo' ">
					<fo:block text-align="center" font-family="Courier" font-size="6.5pt" font-style="italic">
						<xsl:value-of select="." />
					</fo:block>
				</xsl:when>
				<xsl:otherwise>
					<fo:block text-align="center" font-family="sans-serif" font-size="6.5pt">
						<xsl:value-of select="." />
					</fo:block>
				</xsl:otherwise>
			</xsl:choose>
		</fo:table-cell>
	</xsl:template>

	<!-- ******************************************************************** -->
	<!-- Template for drawing planet in house ends -->
	<!-- ******************************************************************** -->

	<!-- ******************************************************************** -->
	<!-- Template for drawing house in chart ends -->
	<!-- ******************************************************************** -->

	<!-- ******************************************************************** -->
	<!-- Template for drawing chart ends -->
	<!-- ******************************************************************** -->


</xsl:stylesheet>