package engage

import qlutchapi "github.com/zh7551069/qlutch-projects/packages/contracts/gen/go"

func strPtr(value string) *string { return &value }

func intPtr(value int64) *int64 { return &value }

// filters is the server-owned vocabulary for the pack home sheets.
// School names stay the attachment 13 English lines. HKU has no street.
// YMCA has no classmate count.
func filters() qlutchapi.CatalogFilters {
	return qlutchapi.CatalogFilters{
		Levels: []qlutchapi.CatalogFilterOption{
			{Id: "ap", Label: "AP 课程"},
			{Id: "university", Label: "大学"},
			{Id: "other", Label: "其他"},
		},
		Subjects: []qlutchapi.CatalogFilterOption{
			{Id: "accounting", Label: "会计"},
			{Id: "ancient-history", Label: "古代史"},
			{Id: "arabic", Label: "阿拉伯语"},
			{Id: "art-design", Label: "艺术与设计"},
			{Id: "bengali", Label: "孟加拉语"},
			{Id: "biology", Label: "生物"},
			{Id: "business", Label: "商业"},
			{Id: "chemistry", Label: "化学"},
			{Id: "chinese", Label: "中文"},
		},
		Schools: []qlutchapi.CatalogSchoolOption{
			{Id: "kgv", Name: "King George V School (KGV)", Street: strPtr("Tin Kwong Road"), Classmate_count: intPtr(848)},
			{Id: "south-island", Name: "South Island School", Street: strPtr("Nam Fung Road"), Classmate_count: intPtr(654)},
			{Id: "kellett", Name: "Kellett School (Kowloon Bay Campus)", Street: strPtr("Lam Hing Street"), Classmate_count: intPtr(581)},
			{Id: "hku", Name: "The University of Hong Kong (HKU)", Street: nil, Classmate_count: intPtr(542)},
			{Id: "island", Name: "Island School", Street: strPtr("Borrett Road"), Classmate_count: intPtr(533)},
			{Id: "ymca", Name: "YMCA of Hong Kong Christian College", Street: strPtr("Chung Yat Street"), Classmate_count: nil},
		},
	}
}
