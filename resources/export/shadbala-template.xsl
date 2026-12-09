<?xml version='1.0'?>
<xsl:stylesheet version="1.1" xmlns:xsl="http://www.w3.org/1999/XSL/Transform" 
xmlns:fo="http://www.w3.org/1999/XSL/Format"  exclude-result-prefixes="fo">	


	<xsl:template match="Shadbalas">
	
		<xsl:apply-templates select="Shadbala" />	
		<xsl:apply-templates select="Bhavabala" />
		<xsl:apply-templates select="Sthanabala" />
		<xsl:apply-templates select="Kalabala" />

	</xsl:template>

	<xsl:template match="Shadbala">

		<!-- TABLE TITLE -->
		<fo:table width="490pt" margin-top="30pt" table-layout="fixed" keep-with-next.within-page="always">
			<fo:table-column column-width="490pt"/>
			<fo:table-body> <fo:table-row> <fo:table-cell padding-top="5pt" padding-after="5pt" >
				<fo:block text-align="center">
					 Shadbala
				</fo:block>
			</fo:table-cell></fo:table-row></fo:table-body>
		</fo:table>

		<fo:table width="490pt"  margin-top="10pt" table-layout="fixed" border-collapse="collapse" border-color="lightgray" border-left-style="solid" border-top-style="solid">
		
			<fo:table-column column-width="96pt"/>
			<fo:table-column column-width="43pt"/>
			<fo:table-column column-width="43pt"/>
			<fo:table-column column-width="43pt"/>
			<fo:table-column column-width="43pt"/>
			<fo:table-column column-width="43pt"/>
			<fo:table-column column-width="43pt"/>
			<fo:table-column column-width="43pt"/>
			<fo:table-column column-width="43pt"/>
			<fo:table-column column-width="50pt"/>
		
			<!-- TABLE HEADER -->

			<fo:table-header> <fo:table-row >

				<xsl:for-each select="Bala[1]/child::node()" >

					<fo:table-cell padding-left="3pt" padding-right="2pt" padding-top="5pt" border-color="lightgray" border-after-style="groove" border-right-style="solid">
						<fo:block font-size="8pt" font-family="sans-serif" font-weight="700">
							<xsl:value-of select="name()" />
						</fo:block>
					</fo:table-cell>

				</xsl:for-each>

			</fo:table-row></fo:table-header>

			<fo:table-body>

				<xsl:for-each select="Bala" >

					<fo:table-row>
						<xsl:for-each select="child::node()">
							<fo:table-cell padding-left="3pt" padding-right="2pt" padding-top="5pt" border-color="lightgray" border-right-style="solid" border-after-style="solid">
								<fo:block font-size="8.5pt" font-family="sans-serif">
									<xsl:value-of select="." />
								</fo:block>
							</fo:table-cell>
						</xsl:for-each>
					</fo:table-row>

				</xsl:for-each>

			</fo:table-body>
		</fo:table>


	</xsl:template>

	<xsl:template match="Bhavabala">

		<!-- TABLE TITLE -->

		<fo:table width="490pt" margin-top="30pt" table-layout="fixed" keep-with-next.within-page="always">
			<fo:table-column column-width="490pt"/>
			<fo:table-body> <fo:table-row> <fo:table-cell padding-top="5pt" padding-after="5pt" >
				<fo:block text-align="center">
					 Bhavabala
				</fo:block>
			</fo:table-cell></fo:table-row></fo:table-body>
		</fo:table>

		<fo:table width="490pt"   margin-top="10pt" table-layout="fixed" border-color="lightgray" border-left-style="solid" border-top-style="solid" >
		
			<fo:table-column column-width="34pt"/>
			<fo:table-column column-width="52pt"/>
			<fo:table-column column-width="88pt"/>
			<fo:table-column column-width="70pt"/>
			<fo:table-column column-width="78pt"/>
			<fo:table-column column-width="74pt"/>
			<fo:table-column column-width="47pt"/>
			<fo:table-column column-width="47pt"/>
		
			<!-- TABLE HEADER -->
			<fo:table-header> <fo:table-row >

				<xsl:for-each select="Bala[1]/child::node()" >

					<fo:table-cell padding-left="3pt" padding-right="2pt" padding-top="5pt"   border-color="lightgray" border-after-style="groove" border-right-style="solid">
			<fo:block  font-size="7.5pt" font-family="sans-serif" font-weight="700">
				<xsl:value-of select="name()" />
			</fo:block>
		</fo:table-cell>
					
				</xsl:for-each>

			</fo:table-row></fo:table-header>

			<fo:table-body >

				<xsl:for-each select="Bala" >

					<fo:table-row>
						<xsl:for-each select="child::node()">
							<fo:table-cell padding-left="3pt" padding-right="2pt" padding-top="5pt" border-color="lightgray" border-right-style="solid" border-after-style="solid">
								<fo:block font-size="8.5pt" font-family="sans-serif">
									<xsl:value-of select="." />
								</fo:block>
							</fo:table-cell>
						</xsl:for-each>
					</fo:table-row>

				</xsl:for-each>

			</fo:table-body>
		</fo:table>

	</xsl:template>
	
	<xsl:template match="Sthanabala">

		<!-- TABLE TITLE -->
		<fo:table width="490pt" margin-top="30pt" table-layout="fixed" keep-with-next.within-page="always">
			<fo:table-column column-width="490pt"/>
			<fo:table-body> <fo:table-row> <fo:table-cell padding-top="5pt" padding-after="5pt" >
				<fo:block text-align="center">
					 Sthanabala
				</fo:block>
			</fo:table-cell></fo:table-row></fo:table-body>
		</fo:table>

		<fo:table width="490pt"  margin-top="10pt" table-layout="fixed" border-color="lightgray" border-left-style="solid" border-top-style="solid" >
		
			<fo:table-column column-width="96pt"/>
			<fo:table-column column-width="43pt"/>
			<fo:table-column column-width="43pt"/>
			<fo:table-column column-width="43pt"/>
			<fo:table-column column-width="43pt"/>
			<fo:table-column column-width="43pt"/>
			<fo:table-column column-width="43pt"/>
			<fo:table-column column-width="43pt"/>
			<fo:table-column column-width="43pt"/>
			<fo:table-column column-width="50pt"/>
		
			<!-- TABLE HEADER -->

			<fo:table-header> <fo:table-row >

				<xsl:for-each select="Bala[1]/child::node()" >

					<fo:table-cell padding-left="3pt" padding-right="2pt" padding-top="5pt" border-color="lightgray" border-after-style="groove" border-right-style="solid">
						<fo:block font-size="8pt" font-family="sans-serif" font-weight="700">
							<xsl:value-of select="name()" />
						</fo:block>
					</fo:table-cell>


				</xsl:for-each>

			</fo:table-row></fo:table-header>

			<fo:table-body >

				<xsl:for-each select="Bala" >

					<fo:table-row>
						<xsl:for-each select="child::node()">
							<fo:table-cell padding-left="3pt" padding-right="2pt" padding-top="5pt" border-color="lightgray" border-right-style="solid" border-after-style="solid">
								<fo:block font-size="8.5pt" font-family="sans-serif">
									<xsl:value-of select="." />
								</fo:block>
							</fo:table-cell>
						</xsl:for-each>
					</fo:table-row>

				</xsl:for-each>

			</fo:table-body>
		</fo:table>


	</xsl:template>

	<xsl:template match="Kalabala" >

		<!-- TABLE TITLE -->
		<fo:table width="490pt" margin-top="30pt" table-layout="fixed" keep-with-next.within-page="always">
			<fo:table-column column-width="490pt"/>
			<fo:table-body> <fo:table-row> <fo:table-cell padding-top="5pt" padding-after="5pt" >
				<fo:block text-align="center">
					 Kalabala
				</fo:block>
			</fo:table-cell></fo:table-row></fo:table-body>
		</fo:table>

		<fo:table width="490pt"  margin-top="10pt" table-layout="fixed" border-color="lightgray" border-left-style="solid" border-top-style="solid" >
		
			<fo:table-column column-width="96pt"/>
			<fo:table-column column-width="43pt"/>
			<fo:table-column column-width="43pt"/>
			<fo:table-column column-width="43pt"/>
			<fo:table-column column-width="43pt"/>
			<fo:table-column column-width="43pt"/>
			<fo:table-column column-width="43pt"/>
			<fo:table-column column-width="43pt"/>
			<fo:table-column column-width="43pt"/>
			<fo:table-column column-width="50pt"/>
		
			<!-- TABLE HEADER -->

			<fo:table-header> <fo:table-row >

				<xsl:for-each select="Bala[1]/child::node()" >

					<fo:table-cell padding-left="3pt" padding-right="2pt" padding-top="5pt" border-color="lightgray" border-after-style="groove" border-right-style="solid">
						<fo:block font-size="8pt" font-family="sans-serif" font-weight="700">
							<xsl:value-of select="name()" />
						</fo:block>
					</fo:table-cell>

				</xsl:for-each>

			</fo:table-row></fo:table-header>

			<fo:table-body >

				<xsl:for-each select="Bala" >

					<fo:table-row>
						<xsl:for-each select="child::node()">
							<fo:table-cell padding-left="3pt" padding-right="2pt" padding-top="5pt" border-color="lightgray" border-right-style="solid" border-after-style="solid">
								<fo:block font-size="8.5pt" font-family="sans-serif">
									<xsl:value-of select="." />
								</fo:block>
							</fo:table-cell>
						</xsl:for-each>
					</fo:table-row>

				</xsl:for-each>

			</fo:table-body>
		</fo:table>


	</xsl:template>


	<xsl:template match="Bala" >

		<xsl:call-template name="table-row" />

	</xsl:template>

</xsl:stylesheet>